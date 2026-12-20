package edu.uqu.hub.resource;

import edu.uqu.hub.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "pptx", "txt", "png", "jpg", "jpeg");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "text/plain", "image/png", "image/jpeg", "application/octet-stream");
    private static final int SIGNATURE_BYTES = 8192;

    private final JdbcTemplate db;
    private final CurrentUser me;
    private final Path root;
    private final long maxSize;

    public ResourceController(JdbcTemplate db, CurrentUser me,
                              @Value("${uquhub.upload-dir}") String dir,
                              @Value("${uquhub.max-file-size}") long maxSize) throws IOException {
        this.db = db;
        this.me = me;
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        this.maxSize = maxSize;
        Files.createDirectories(root);
    }

    /** Public list: only APPROVED resources are ever returned. */
    /** Resource types a mentor can choose; files uploaded without a type are OTHER. */
    static final List<String> CATEGORIES = List.of("LECTURE", "LAB", "SUMMARY", "PRACTICE", "OTHER");

    /** Approved resources, optionally filtered by course and by type. */
    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) Long courseId,
                                          @RequestParam(required = false) String category) {
        String type = normalizeCategory(category, null);
        StringBuilder sql = new StringBuilder(
                "SELECT r.id,r.course_id,r.uploader_id,r.title,r.description,r.category,r.original_file_name,"
                        + "r.content_type,r.file_size,r.uploaded_at,c.course_code,c.name course_name,c.name_ar course_name_ar,"
                        + "u.full_name uploader "
                        + "FROM resources r JOIN courses c ON c.id=r.course_id JOIN users u ON u.id=r.uploader_id "
                        + "WHERE r.moderation_status='APPROVED'");
        List<Object> args = new ArrayList<>();
        if (courseId != null) {
            sql.append(" AND r.course_id=?");
            args.add(courseId);
        }
        if (type != null) {
            sql.append(" AND r.category=?");
            args.add(type);
        }
        sql.append(" ORDER BY r.uploaded_at DESC");
        return db.queryForList(sql.toString(), args.toArray());
    }

    /** Upper-cases a type and checks it is known; a blank value becomes {@code fallback}. */
    static String normalizeCategory(String category, String fallback) {
        if (category == null || category.isBlank()) {
            return fallback;
        }
        String type = category.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(type)) {
            throw new IllegalArgumentException("Unknown resource type");
        }
        return type;
    }

    /** Mentors only (enforced here on the server, not just by hiding the form). The file waits for admin approval. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('MENTOR')")
    public Map<String, Object> upload(@RequestParam("courseId") long courseId,
                                      @RequestParam("title") String title,
                                      @RequestParam(value = "description", required = false) String description,
                                      @RequestParam(value = "category", required = false) String category,
                                      @RequestPart("file") MultipartFile file,
                                      Authentication a) throws IOException {
        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.isEmpty() || cleanTitle.length() > 180) {
            throw new IllegalArgumentException("Title is required (maximum 180 characters)");
        }
        if (description != null && description.length() > 1000) {
            throw new IllegalArgumentException("Description must be at most 1000 characters");
        }
        String type = normalizeCategory(category, "OTHER");
        if (file.isEmpty() || file.getSize() > maxSize) {
            throw new IllegalArgumentException("File must be between 1 byte and 10 MB");
        }
        String original = sanitizeFileName(file.getOriginalFilename());
        String extension = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("File type is not allowed");
        }
        String mime = Objects.requireNonNullElse(file.getContentType(), "application/octet-stream");
        if (!ALLOWED_MIME_TYPES.contains(mime)) {
            throw new IllegalArgumentException("Unsupported content type");
        }
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(SIGNATURE_BYTES);
        }
        if (!FileSignatureValidator.matches(extension, head)) {
            throw new IllegalArgumentException("File content does not match its extension");
        }
        Integer courseExists = db.queryForObject("SELECT COUNT(*) FROM courses WHERE id=?", Integer.class, courseId);
        if (courseExists == null || courseExists == 0) {
            throw new IllegalArgumentException("Course not found");
        }

        String stored = UUID.randomUUID() + "." + extension;   // random name: the client never controls the path
        Path target = root.resolve(stored);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            db.update("INSERT INTO resources(course_id,uploader_id,title,description,category,stored_file_name,"
                            + "original_file_name,content_type,file_size) VALUES(?,?,?,?,?,?,?,?,?)",
                    courseId, me.id(a), cleanTitle, description, type, stored, original, mime, file.getSize());
        } catch (RuntimeException e) {
            Files.deleteIfExists(target);                       // do not leave an orphan file behind
            throw e;
        }
        return Map.of("message", "Resource uploaded and sent for admin review");
    }

    /** File types a browser can show safely in a tab; anything else is always downloaded. */
    private static final Map<String, MediaType> PREVIEW_TYPES = Map.of(
            "pdf", MediaType.APPLICATION_PDF,
            "png", MediaType.IMAGE_PNG,
            "jpg", MediaType.IMAGE_JPEG,
            "jpeg", MediaType.IMAGE_JPEG,
            "txt", new MediaType("text", "plain", StandardCharsets.UTF_8));

    /** Downloads the file. */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable long id, Authentication auth) {
        return serve(id, auth, false);
    }

    /** Opens a PDF, image or text file in the browser so it can be read before downloading. */
    @GetMapping("/{id}/view")
    public ResponseEntity<Resource> view(@PathVariable long id, Authentication auth) {
        return serve(id, auth, true);
    }

    /**
     * Signed-in users can open approved files. An admin can also open a pending file, so it can be checked
     * before it is approved. Removed files cannot be opened by anyone.
     */
    private ResponseEntity<Resource> serve(long id, Authentication auth, boolean inline) {
        boolean admin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String visible = admin ? "('APPROVED','PENDING')" : "('APPROVED')";
        Map<String, Object> r = db.queryForMap(
                "SELECT stored_file_name,original_file_name,content_type FROM resources"
                        + " WHERE id=? AND moderation_status IN " + visible, id);
        String stored = (String) r.get("stored_file_name");
        Path file = root.resolve(stored).normalize();
        if (!file.startsWith(root) || !Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        String extension = stored.substring(stored.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        MediaType previewType = PREVIEW_TYPES.get(extension);
        boolean showInBrowser = inline && previewType != null;
        MediaType type = showInBrowser ? previewType : MediaType.parseMediaType((String) r.get("content_type"));
        ContentDisposition.Builder disposition = showInBrowser ? ContentDisposition.inline() : ContentDisposition.attachment();
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition
                        .filename((String) r.get("original_file_name"), StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(file));
    }

    /** Keeps only the file name (no directories) and removes control characters. */
    static String sanitizeFileName(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String n = name.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").trim();
        if (n.isEmpty()) {
            return "file";
        }
        return n.length() > 255 ? n.substring(n.length() - 255) : n;
    }

    static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
