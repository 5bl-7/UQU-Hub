package edu.uqu.hub.api;
import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/courses") public class CourseApiController {private final JdbcTemplate db; public CourseApiController(JdbcTemplate db){this.db=db;}
 @GetMapping public List<Map<String,Object>> all(){return db.queryForList("SELECT id,course_code,name,name_ar,description FROM courses ORDER BY course_code");}
}
