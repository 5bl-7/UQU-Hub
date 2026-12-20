const $ = (s) => document.querySelector(s);
const state = {
  user: null,
  lang: localStorage.getItem("uqu-lang") || "en",
  courses: [],
  mentors: [],
  bookings: [],
  resources: [],
};
const T = {
  en: {
    navFeatures: "Features",
    navHow: "How it works",
    login: "Log in",
    getStarted: "Get started",
    eyebrow: "YOUR ACADEMIC COMMUNITY",
    heroTitle: "Your next breakthrough<br><em>starts with a conversation.</em>",
    heroText:
      "Connect with experienced peers, book focused mentoring sessions, and find the resources that make difficult courses feel possible.",
    findMentor: "Find a mentor",
    discover: "Discover how it works",
    proof: "A stronger way to learn, together.",
    oneOnOne: "One-on-one sessions",
    sharedNotes: "Shared notes",
    courseResources: "Course resources",
    peerRated: "Peer rated",
    statMentor: "Find your mentor",
    statBook: "Book your session",
    statGrow: "Learn and grow",
    builtFor: "BUILT FOR UQU STUDENTS",
    featureTitle: "Everything you need to<br><em>move forward.</em>",
    featureText: "A single place for academic support, peer knowledge, and meaningful progress.",
    f1Title: "Peer mentoring",
    f1Text: "Learn from students who have already mastered the courses you're taking.",
    f2Title: "Easy scheduling",
    f2Text: "Find a time that works, request a session, and keep every booking organized.",
    f3Title: "Shared resources",
    f3Text: "Discover useful notes and study materials shared by your university community.",
    simpleProcess: "A SIMPLE PROCESS",
    howTitle: "Support is closer<br>than you think.",
    howText: "From finding the right peer to reviewing your progress, UQU Hub keeps the journey simple.",
    joinCommunity: "Join the community ↗",
    step1: "Explore mentors",
    step1Text: "Browse by course and discover peer mentors.",
    step2: "Request a session",
    step2Text: "Choose an available time and share what you need help with.",
    step3: "Make progress",
    step3Text: "Meet, learn, and share feedback with your mentor.",
    footer: "Built to help the UQU CS community learn together.",
  },
  ar: {
    navFeatures: "المميزات",
    navHow: "كيف يعمل",
    login: "تسجيل الدخول",
    getStarted: "ابدأ الآن",
    eyebrow: "مجتمعك الأكاديمي",
    heroTitle: "خطوتك القادمة نحو التميز<br><em>تبدأ بمحادثة.</em>",
    heroText: "تواصل مع زملاء متميزين، واحجز جلسات إرشاد، واكتشف المصادر التي تجعل المواد الصعبة أسهل.",
    findMentor: "ابحث عن مرشد",
    discover: "اكتشف كيف يعمل",
    proof: "طريقة أفضل للتعلم معًا.",
    oneOnOne: "جلسات فردية",
    sharedNotes: "ملخصات مشتركة",
    courseResources: "مصادر المقررات",
    peerRated: "تقييم الطلاب",
    statMentor: "اعثر على مرشدك",
    statBook: "احجز جلستك",
    statGrow: "تعلم وتطور",
    builtFor: "صُمم لطلاب أم القرى",
    featureTitle: "كل ما تحتاجه<br><em>للتقدم والنجاح.</em>",
    featureText: "مكان واحد للدعم الأكاديمي وتبادل المعرفة وتحقيق التقدم.",
    f1Title: "الإرشاد بين الزملاء",
    f1Text: "تعلم من طلاب سبق لهم إتقان المقررات التي تدرسها.",
    f2Title: "حجز سهل",
    f2Text: "اختر الوقت المناسب وأرسل طلب الجلسة وتابع حجوزاتك.",
    f3Title: "مصادر مشتركة",
    f3Text: "اكتشف الملخصات والمواد الدراسية التي يشاركها مجتمعك الجامعي.",
    simpleProcess: "خطوات بسيطة",
    howTitle: "الدعم أقرب<br>مما تتوقع.",
    howText: "من العثور على المرشد المناسب إلى متابعة تقدمك، نجعل رحلتك أسهل.",
    joinCommunity: "انضم إلى المجتمع ↗",
    step1: "استكشف المرشدين",
    step1Text: "ابحث حسب المقرر وتعرف على المرشدين.",
    step2: "اطلب جلسة",
    step2Text: "اختر موعدًا متاحًا واشرح ما تحتاج المساعدة فيه.",
    step3: "حقق تقدمًا",
    step3Text: "التقِ بمرشدك وتعلم وشارك تقييمك.",
    footer: "صُنع لمساعدة مجتمع علوم الحاسب في أم القرى على التعلم معًا.",
  },
};
function tr(k) {
  return T[state.lang][k] || k;
}
function applyLang() {
  document.documentElement.lang = state.lang;
  document.documentElement.dir = state.lang === "ar" ? "rtl" : "ltr";
  document.querySelectorAll("[data-i]").forEach((e) => (e.innerHTML = tr(e.dataset.i)));
  $("#lang-toggle").textContent = state.lang === "ar" ? "English" : "عربي";
  localStorage.setItem("uqu-lang", state.lang);
}
const AR = {
  "No available time slots for this mentor": "لا توجد مواعيد متاحة لهذا المرشد",
  "Request a session": "طلب جلسة",
  "Course": "المقرر",
  "Available time": "الموعد المتاح",
  "What do you need help with?": "ما الذي تحتاج المساعدة فيه؟",
  "Send request": "إرسال الطلب",
  "Booking request sent": "تم إرسال طلب الحجز",
  "Student": "الطالب",
  "Mentor": "المرشد",
  "Date": "التاريخ",
  "Status": "الحالة",
  "Action": "الإجراء",
  "Accept": "قبول",
  "Reject": "رفض",
  "Complete": "إكمال",
  "Cancel": "إلغاء",
  "Rate": "تقييم",
  "No bookings yet.": "لا توجد حجوزات بعد.",
  "PENDING": "قيد الانتظار",
  "ACCEPTED": "مقبول",
  "REJECTED": "مرفوض",
  "CANCELLED": "ملغي",
  "COMPLETED": "مكتمل",
  "AVAILABLE": "متاح",
  "BOOKED": "محجوز",
  "ACTIVE": "نشط",
  "SUSPENDED": "موقوف",
  "STUDENT": "طالب",
  "MENTOR": "مرشد",
  "ADMIN": "مدير",
  "Approved resources": "المصادر المعتمدة",
  "Files shared by approved mentors": "ملفات يشاركها المرشدون المعتمدون",
  "＋ Upload resource": "＋ رفع مصدر",
  "Download ↓": "تحميل ↓",
  "No approved resources yet.": "لا توجد مصادر معتمدة بعد.",
  "Upload a resource": "رفع مصدر",
  "Title": "العنوان",
  "Description": "الوصف",
  "Submit for review": "إرسال للمراجعة",
  "View": "عرض",
  "Type": "النوع",
  "All types": "كل الأنواع",
  "All courses": "كل المقررات",
  "Lecture": "محاضرة",
  "Lab": "عملي",
  "Summary": "ملخص",
  "Practice questions": "أسئلة تدريبية",
  "Other": "أخرى",
  "No resources match these filters.": "لا توجد ملفات مطابقة لهذا البحث.",
  "Unknown resource type": "نوع الملف غير معروف",
  "Topic": "الموضوع",
  "New": "جديد",
  "Awaiting approval": "بانتظار الموافقة",
  "Password": "كلمة المرور",
  "Remove this resource?": "هل تريد حذف هذا المصدر؟",
  "This mentor has not chosen any courses yet": "لم يحدد هذا المرشد أي مقرر بعد",
  "You already have a session at this time": "لديك جلسة أخرى في هذا الوقت",
  "Your account is no longer active": "حسابك لم يعد نشطًا",
  "File (PDF, DOCX, PPTX, TXT, PNG, JPG — max 10 MB)":
    "الملف (PDF، DOCX، PPTX، TXT، PNG، JPG — الحد الأقصى 10 ميجابايت)",
  "Profile": "الملف الشخصي",
  "Short bio": "نبذة قصيرة",
  "Academic year": "السنة الدراسية",
  "Courses you mentor": "المقررات التي تُرشد فيها",
  "Save profile": "حفظ الملف",
  "Add availability": "إضافة موعد متاح",
  "Pick a day": "اختر اليوم",
  "Pick a start time": "اختر وقت البداية",
  "hours": "ساعات",
  "min": "دقيقة",
  "Sunrise": "الشروق",
  "Sunset": "الغروب",
  "in Makkah": "في مكة المكرمة",
  "Each day shows its Umm Al-Qura date and the moon": "كل يوم معه تاريخه بتقويم أم القرى وشكل القمر",
  "Previous month": "الشهر السابق",
  "Next month": "الشهر التالي",
  "Taken": "محجوز",
  "New slot": "الموعد الجديد",
  "Length": "المدة",
  "30 min": "30 دقيقة",
  "1 hour": "ساعة",
  "1½ hours": "ساعة ونصف",
  "2 hours": "ساعتان",
  "Tap a time on the timeline": "اختر وقتاً من الشريط",
  "This overlaps a slot you already have": "هذا الوقت يتعارض مع موعد عندك",
  "You have slots on this day": "عندك مواعيد في هذا اليوم",
  "Availability added": "تمت إضافة الموعد",
  "Start": "البداية",
  "End": "النهاية",
  "Add slot": "إضافة الموعد",
  "Remove": "حذف",
  "No availability added.": "لم تتم إضافة مواعيد بعد.",
  "Profile saved": "تم حفظ الملف الشخصي",
  "Administration": "الإدارة",
  "Review mentor applications, manage user accounts, and moderate resources.":
    "راجع طلبات المرشدين، وأدر الحسابات، وراقب المصادر.",
  "Create a user account": "إنشاء حساب مستخدم",
  "Full name": "الاسم الكامل",
  "UQU email": "البريد الجامعي",
  "Role": "الدور",
  "Create account": "إنشاء الحساب",
  "Mentor accounts require admin approval before they can sign in.":
    "حسابات المرشدين تحتاج موافقة الإدارة قبل تسجيل الدخول.",
  "Pending mentor applications": "طلبات المرشدين المعلّقة",
  "Approve": "اعتماد",
  "Approve all": "اعتماد الكل",
  "Approve all pending resources?": "هل تريد اعتماد كل المصادر قيد المراجعة؟",
  "Pending resources approved": "تم اعتماد المصادر",
  "No pending mentors.": "لا توجد طلبات معلّقة.",
  "Pending resources": "المصادر قيد المراجعة",
  "No pending resources.": "لا توجد مصادر قيد المراجعة.",
  "User accounts": "حسابات المستخدمين",
  "Name": "الاسم",
  "Email": "البريد",
  "Actions": "الإجراءات",
  "Suspend": "إيقاف",
  "Activate": "تفعيل",
  "Delete": "حذف",
  "Protected": "محمي",
  "users": "المستخدمون",
  "mentorsPending": "مرشدون بانتظار الاعتماد",
  "bookings": "الحجوزات",
  "resourcesPending": "مصادر قيد المراجعة",
  "Rate this session": "قيّم هذه الجلسة",
  "Score": "الدرجة",
  "Optional feedback": "ملاحظات (اختياري)",
  "Submit rating": "إرسال التقييم",
  "Thanks for your feedback": "شكرًا على ملاحظاتك",
  "No notifications": "لا توجد إشعارات",
  "Notifications": "الإشعارات",
  "NEW": "جديد",
  "Peer mentor": "مرشد من الزملاء",
  "completed sessions": "جلسات مكتملة",
  "Loading your workspace…": "جارٍ تحميل مساحتك…",
  "Something went wrong": "حدث خطأ ما",
  "Booking updated": "تم تحديث الحجز",
  "Accepted booking not found": "لم يتم العثور على حجز مقبول",
  "Meeting": "اللقاء",
  "All bookings": "كل الحجوزات",
  "Follow every session between students and mentors.": "تابع كل الجلسات بين الطلاب والمرشدين.",
  "Search by student or mentor": "ابحث باسم الطالب أو المرشد",
  "All statuses": "كل الحالات",
  "No bookings match this filter.": "لا توجد حجوزات تطابق هذا البحث.",
  "On the platform": "في المنصة",
  "Accounts and approvals": "الحسابات والموافقات",
  "Sessions between students and mentors": "الجلسات بين الطلاب والمرشدين",
  "Reviews": "التقييمات",
  "review": "تقييم",
  "reviews": "تقييمات",
  "No comment": "بدون تعليق",
  "No reviews yet": "لا توجد تقييمات بعد",
  "Reviews are shown without student names.": "تظهر التقييمات بدون أسماء الطلاب.",
  "A student rated your session": "قيّم طالب جلستك",
  "You have already rated this session": "قيّمت هذه الجلسة من قبل",
  "Meeting details": "تفاصيل اللقاء",
  "Accept request": "قبول الطلب",
  "Tell the student where the session happens.": "حدّد للطالب مكان الجلسة أو رابطها.",
  "How will you meet?": "كيف ستلتقيان؟",
  "In person": "حضوري",
  "Online": "عن بُعد",
  "On campus or another place": "في الجامعة أو أي مكان آخر",
  "Where?": "المكان",
  "e.g. Library, study room 3": "مثال: المكتبة، قاعة المذاكرة 3",
  "Meeting link": "رابط الاجتماع",
  "Discord, Microsoft Teams or Zoom link": "رابط Discord أو Microsoft Teams أو Zoom",
  "Only Discord, Microsoft Teams or Zoom links": "يُقبل فقط رابط Discord أو Microsoft Teams أو Zoom",
  "Note for the student (optional)": "ملاحظة للطالب (اختياري)",
  "e.g. Bring your lab sheet": "مثال: أحضر ورقة العملي",
  "Save details": "حفظ التفاصيل",
  "Join on": "انضم عبر",
  "Meeting details saved": "تم حفظ تفاصيل اللقاء",
  "The meeting details of your session were updated": "تم تحديث تفاصيل لقاء جلستك",
  "Write where the session will take place": "اكتب مكان الجلسة",
  "Add a Discord, Microsoft Teams or Zoom link": "أضف رابط Discord أو Microsoft Teams أو Zoom",
  "Choose whether the session is in person or online": "اختر هل الجلسة حضورية أو عن بُعد",
  "Account deleted": "تم حذف الحساب",
  "Log out?": "تسجيل الخروج؟",
  "Account created. Please sign in.": "تم إنشاء الحساب. سجّل الدخول من فضلك.",
  "Registration submitted. Mentor approval is required.": "تم إرسال التسجيل. يلزم اعتماد المرشد من الإدارة.",
  "Use your UQU university email": "استخدم بريدك الجامعي لجامعة أم القرى",
  "Role must be STUDENT or MENTOR": "يجب أن يكون الدور طالبًا أو مرشدًا",
  "Validation failed": "فشل التحقق من البيانات",
  "Password must contain at least one letter and one digit":
    "يجب أن تحتوي كلمة المرور على حرف ورقم على الأقل",
  "Email or password is incorrect, or the account is awaiting approval":
    "البريد أو كلمة المرور غير صحيحة، أو الحساب بانتظار الاعتماد",
  "Too many failed sign-in attempts. Please try again later.": "محاولات دخول فاشلة كثيرة. حاول لاحقًا.",
  "A conflicting record already exists": "السجل موجود مسبقًا",
  "You do not have permission to perform this action": "ليست لديك صلاحية لتنفيذ هذا الإجراء",
  "Authentication required": "يلزم تسجيل الدخول",
  "This slot is no longer available": "هذا الموعد لم يعد متاحًا",
  "Mentor does not teach this course": "هذا المرشد لا يُدرّس هذا المقرر",
  "Choose a future time range": "اختر فترة زمنية مستقبلية",
  "This time overlaps an existing slot": "هذا الوقت يتداخل مع موعد موجود",
  "Only your completed sessions can be rated": "يمكنك تقييم جلساتك المكتملة فقط",
  "File type is not allowed": "نوع الملف غير مسموح",
  "File content does not match its extension": "محتوى الملف لا يطابق امتداده",
  "File must be between 1 byte and 10 MB": "يجب أن يكون حجم الملف بين 1 بايت و10 ميجابايت",
  "Resource uploaded and sent for admin review": "تم رفع المصدر وإرساله لمراجعة الإدارة",
  "You received a new mentoring request": "وصلك طلب إرشاد جديد",
  "Your mentoring request was accepted": "تم قبول طلب الإرشاد الخاص بك",
  "Your mentoring request was rejected": "تم رفض طلب الإرشاد الخاص بك",
  "Your mentoring session has been marked completed": "تم تسجيل جلستك كمكتملة",
  "A student cancelled a mentoring request": "ألغى طالب طلب الإرشاد",
};
function x(s) {
  return state.lang === "ar" && AR[s] ? AR[s] : s;
}
function csrf() {
  const m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return m ? decodeURIComponent(m[1]) : "";
}
// Dates follow the site language (Gregorian calendar, Western digits), not the browser's language.
function dateLocale() {
  return state.lang === "ar" ? "ar-SA-u-ca-gregory-nu-latn" : "en-GB";
}
function fmtDateTime(v) {
  return new Date(v).toLocaleString(dateLocale(), { day: "numeric", month: "short", year: "numeric", hour: "numeric", minute: "2-digit", hour12: true });
}
function fmtTime(v) {
  return new Date(v).toLocaleTimeString(dateLocale(), { hour: "numeric", minute: "2-digit", hour12: true });
}
// A slot as "16 Dec 2026, 7:00 pm – 7:30 pm · 30 min", so its length is always visible
function durText(start, end) {
  const min = Math.round((new Date(end) - new Date(start)) / 60000);
  const known = { 30: "30 min", 60: "1 hour", 90: "1½ hours", 120: "2 hours" };
  if (known[min]) return x(known[min]);
  if (min % 60 === 0) return `${min / 60} ${x("hours")}`;
  return `${min} ${x("min")}`;
}
function fmtSlot(start, end) {
  if (!end) return fmtDateTime(start);
  return `${fmtDateTime(start)} – ${fmtTime(end)} · ${durText(start, end)}`;
}
// The same slot on two lines for booking tables: the day, then the times and the length
function slotCell(start, end) {
  const day = new Date(start).toLocaleDateString(dateLocale(), { day: "numeric", month: "short", year: "numeric" });
  return `<span class="when"><b>${day}</b><span>${fmtTime(start)} – ${fmtTime(end)} · ${durText(start, end)}</span></span>`;
}
// ---- Slot picker: pick a day, then a start time on a 24-hour timeline coloured like the sky through the day ----
const p2 = (n) => String(n).padStart(2, "0");
const SKY_FROM = 0; // midnight
const SKY_TO = 24 * 60; // midnight
const SKY_STEP = 30; // minutes per cell
const SLOT_LENGTHS = [
  [30, "30 min"],
  [60, "1 hour"],
  [90, "1½ hours"],
  [120, "2 hours"],
];
function isoLocal(d) {
  return `${d.getFullYear()}-${p2(d.getMonth() + 1)}-${p2(d.getDate())}T${p2(d.getHours())}:${p2(d.getMinutes())}:00`;
}
function fmtHour(h) {
  return new Date(2000, 0, 1, h).toLocaleTimeString(dateLocale(), { hour: "numeric", hour12: true });
}
function fmtLongDay(d) {
  return new Date(d).toLocaleDateString(dateLocale(), { weekday: "long", day: "numeric", month: "long" });
}
function fmtFullDay(d) {
  return new Date(d).toLocaleDateString(dateLocale(), { weekday: "long", day: "numeric", month: "long", year: "numeric" });
}
// Umm Al-Qura (Hijri) date of a day, in the site language
function hijriLocale() {
  return state.lang === "ar" ? "ar-SA-u-ca-islamic-umalqura-nu-latn" : "en-u-ca-islamic-umalqura";
}
function hijriParts(d, opts) {
  const out = {};
  new Intl.DateTimeFormat(hijriLocale(), opts).formatToParts(d).forEach((p) => (out[p.type] = p.value));
  return out;
}
function hijriLong(d) {
  const p = hijriParts(d, { day: "numeric", month: "long", year: "numeric" });
  return `${p.day} ${p.month} ${p.year}`;
}
// Moon phase from the mean lunar month (0 = new moon, 0.5 = full moon), drawn as a small lit disc
function moonPhase(d) {
  const lunar = 29.530588853;
  const days = (d.getTime() - Date.UTC(2000, 0, 6, 18, 14)) / 86400000;
  return (((days % lunar) + lunar) % lunar) / lunar;
}
function moonIcon(d) {
  const p = moonPhase(d);
  const k = Math.cos(2 * Math.PI * p);
  const rx = (Math.abs(k) * 7).toFixed(2);
  const waxing = p < 0.5;
  const inner = waxing ? (k > 0 ? 0 : 1) : k > 0 ? 1 : 0;
  return `<svg class="moon" width="14" height="14" viewBox="0 0 14 14" aria-hidden="true"><circle cx="7" cy="7" r="7" fill="#e6e3f4"/><path d="M7 0A7 7 0 0 ${waxing ? 1 : 0} 7 14A${rx} 7 0 0 ${inner} 7 0Z" fill="#f2c35f"/></svg>`;
}
function calTitle(y, m) {
  const first = new Date(y, m, 1, 12);
  const last = new Date(y, m + 1, 0, 12);
  const a = hijriParts(first, { month: "long", year: "numeric" });
  const b = hijriParts(last, { month: "long", year: "numeric" });
  const hijri = a.year === b.year ? (a.month === b.month ? `${a.month} ${a.year}` : `${a.month} – ${b.month} ${b.year}`) : `${a.month} ${a.year} – ${b.month} ${b.year}`;
  return `<b>${esc(first.toLocaleDateString(dateLocale(), { month: "long", year: "numeric" }))}</b><span>${esc(hijri)}</span>`;
}
function calGrid(y, m, taken, selected) {
  const busy = new Set(taken.map(([s]) => String(s).slice(0, 10)));
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const first = new Date(y, m, 1);
  const d = new Date(y, m, 1 - first.getDay()); // the Sunday on or before the 1st
  const weeks = Math.ceil((first.getDay() + new Date(y, m + 1, 0).getDate()) / 7);
  let html = "";
  for (let i = 0; i < 7; i++) {
    const wd = new Date(2023, 0, 1 + i); // 1 Jan 2023 was a Sunday
    html += `<div class="cal-dow${i > 4 ? " weekend" : ""}">${esc(wd.toLocaleDateString(dateLocale(), { weekday: "short" }))}</div>`;
  }
  for (let n = 0; n < weeks * 7; n++) {
    const key = isoLocal(d).slice(0, 10);
    const noon = new Date(d.getFullYear(), d.getMonth(), d.getDate(), 12);
    const h = hijriParts(noon, { day: "numeric", month: "short" });
    const cls = ["cal-day", d.getMonth() !== m ? "out" : "", d.getDay() > 4 ? "weekend" : "", +d === +today ? "today" : ""].filter(Boolean).join(" ");
    const label = `${fmtFullDay(d)}, ${hijriLong(noon)}${busy.has(key) ? ` (${x("You have slots on this day")})` : ""}`;
    html += `<button type="button" class="${cls}" data-day="${key}" aria-pressed="${key === selected}" aria-label="${esc(label)}"${d < today ? " disabled" : ""}><b>${d.getDate()}</b><small><span>${esc(h.day)}</span> <span class="hm">${esc(h.month)}</span></small>${moonIcon(noon)}${busy.has(key) ? '<i class="busy-dot"></i>' : ""}</button>`;
    d.setDate(d.getDate() + 1);
  }
  return html;
}
// Sunrise and sunset in Makkah (Umm Al-Qura University), in decimal hours of Saudi time (UTC+3).
// NOAA solar formula; within about a minute of published tables.
function sunTimes(day) {
  const [y, m, d] = day.split("-").map(Number);
  const lat = 21.4225;
  const lng = 39.8262;
  const rad = Math.PI / 180;
  const doy = Math.round((Date.UTC(y, m - 1, d) - Date.UTC(y, 0, 0)) / 86400000);
  const g = ((2 * Math.PI) / 365) * (doy - 1);
  const eqt = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
  const decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
  const ha = Math.acos(Math.cos(90.833 * rad) / (Math.cos(lat * rad) * Math.cos(decl)) - Math.tan(lat * rad) * Math.tan(decl)) / rad;
  return [(720 - 4 * (lng + ha) - eqt + 180) / 60, (720 - 4 * (lng - ha) - eqt + 180) / 60];
}
// The sky through the day, with dawn and dusk placed at that day's real sunrise and sunset
function skyGradient(rise, set, dir) {
  const noon = (rise + set) / 2;
  const stops = [
    [0, "#121c3d"],
    [rise - 1.4, "#1b2750"],
    [rise - 0.75, "#3d4a86"],
    [rise - 0.3, "#b98fb8"],
    [rise - 0.05, "#f4b58f"],
    [rise + 0.35, "#ffd39a"],
    [rise + 1.2, "#fff0d4"],
    [rise + 2.6, "#e9f3ff"],
    [noon, "#d4e6ff"],
    [set - 2.2, "#e3eeff"],
    [set - 1, "#ffe7bf"],
    [set - 0.3, "#ffbf86"],
    [set + 0.05, "#f59b8e"],
    [set + 0.35, "#c98bb8"],
    [set + 0.8, "#6a5fa8"],
    [set + 1.4, "#26326a"],
    [24, "#121c3d"],
  ];
  return `linear-gradient(${dir}, ${stops.map(([h, c]) => `${c} ${((h / 24) * 100).toFixed(2)}%`).join(", ")})`;
}
function atHour(day, h) {
  const d = new Date(`${day}T00:00:00`);
  d.setMinutes(Math.round(h * 60));
  return d;
}
function skyCells(day, taken) {
  const now = Date.now();
  let html = "";
  for (let m = SKY_FROM; m < SKY_TO; m += SKY_STEP) {
    const t = `${p2(Math.floor(m / 60))}:${p2(m % 60)}`;
    const start = new Date(`${day}T${t}:00`).getTime();
    const end = start + SKY_STEP * 60000;
    const past = start <= now;
    const busy = taken.some(([a, b]) => new Date(a).getTime() < end && new Date(b).getTime() > start);
    const label = fmtTime(start);
    html += `<button type="button" class="sky-cell${past ? " past" : ""}${busy ? " taken" : ""}" data-time="${t}" data-label="${esc(label)}" aria-pressed="false" aria-label="${esc(busy ? `${label} (${x("Taken")})` : label)}"${past || busy ? " disabled" : ""}></button>`;
  }
  for (const h of sunTimes(day)) html += `<i class="sun-tick" style="inset-inline-start: ${((h / 24) * 100).toFixed(2)}%" aria-hidden="true"></i>`;
  return html;
}
function skyHours() {
  let html = "";
  for (let h = 0; h < 24; h += 3) html += `<span style="grid-column: ${h * 2 + 1} / span 6">${esc(fmtHour(h))}</span>`;
  return html;
}
function slotPicker(slots) {
  const taken = slots.filter((s) => s.slot_status !== "UNAVAILABLE").map((s) => [s.starts_at, s.ends_at]);
  return `<form id="slot-form" class="slot-picker" data-taken="${esc(JSON.stringify(taken))}"><div class="sp-row"><div><h3>${x("Pick a day")}</h3><p class="sp-sub">${x("Each day shows its Umm Al-Qura date and the moon")}</p></div><div class="cal-nav"><button type="button" class="sp-arrow" data-month="-1" aria-label="${x("Previous month")}">‹</button><div class="cal-title"></div><button type="button" class="sp-arrow" data-month="1" aria-label="${x("Next month")}">›</button></div></div><div class="cal"></div><div class="sp-row"><h3>${x("Pick a start time")}</h3><div class="sky-legend"><i class="lg-taken"></i>${x("Taken")}<i class="lg-new"></i>${x("New slot")}</div></div><div class="sky-scroll"><div class="sky" role="group" aria-label="${x("Pick a start time")}"></div><div class="sky-hours">${skyHours()}</div></div><p class="sun-note"></p><div class="sp-row"><h3>${x("Length")}</h3><div class="len-chips" role="group" aria-label="${x("Length")}">${SLOT_LENGTHS.map(([m, l]) => `<button type="button" class="len-chip" data-len="${m}" aria-pressed="${m === 60}">${x(l)}</button>`).join("")}</div></div><div class="sp-ticket"><div class="sp-ticket-text"><small>${x("New slot")}</small><b class="sp-day"></b><span class="sp-hijri"></span><span class="sp-range"></span><span class="sp-warn" hidden>${x("This overlaps a slot you already have")}</span></div><button class="btn btn-primary" disabled>${x("Add slot")}</button></div></form>`;
}
function courseTitle(name, nameAr) {
  return state.lang === "ar" && nameAr ? nameAr : name;
}
function fileType(name) {
  const dot = String(name || "").lastIndexOf(".");
  return dot > 0 ? name.slice(dot + 1).toUpperCase() : "FILE";
}
function canPreview(name) {
  return /\.(pdf|png|jpe?g|txt)$/i.test(String(name || ""));
}
function errMsg(d, status) {
  if (d && d.fieldErrors) {
    const m = Object.values(d.fieldErrors)
      .filter(Boolean)
      .map((v) => x(v));
    if (m.length) return m.join(" · ");
  }
  return x((d && (d.error || d.message)) || `Request failed (${status})`);
}
// ---- Where a session happens: in person (a place) or online (a Discord, Teams or Zoom link) ----
// Same rule as the server: https only, and only these services or their sub-domains.
function meetingService(link) {
  try {
    const u = new URL(String(link || "").trim());
    if (u.protocol !== "https:") return null;
    const h = u.hostname.toLowerCase();
    const is = (d) => h === d || h.endsWith("." + d);
    if (is("zoom.us")) return "Zoom";
    if (is("teams.microsoft.com") || is("teams.live.com")) return "Microsoft Teams";
    if (is("discord.gg") || is("discord.com")) return "Discord";
  } catch (e) {}
  return null;
}
function meetingCell(b) {
  const note = b.mentor_note ? `<small class="meet-note" dir="auto">${esc(b.mentor_note)}</small>` : "";
  if (b.meeting_mode === "ONLINE" && b.meeting_link) {
    const service = meetingService(b.meeting_link);
    const link =
      service && b.booking_status === "ACCEPTED" && state.user?.role !== "ADMIN"
        ? `<a class="meet-link" href="${esc(b.meeting_link)}" target="_blank" rel="noopener noreferrer">${x("Join on")} ${esc(service)}</a>`
        : `<span>${esc(service || "")}</span>`;
    return `<div class="meet"><span class="meet-tag online">${x("Online")}</span>${link}${note}</div>`;
  }
  if (b.meeting_mode === "IN_PERSON")
    return `<div class="meet"><span class="meet-tag">${x("In person")}</span><span dir="auto">${esc(b.meeting_place || "")}</span>${note}</div>`;
  return note ? `<div class="meet">${note}</div>` : "—";
}
const PIN_ICON = `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 22s7-6.2 7-12a7 7 0 1 0-14 0c0 5.8 7 12 7 12z"/><circle cx="12" cy="10" r="2.6"/></svg>`;
const SCREEN_ICON = `<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="4" width="18" height="12" rx="2.5"/><path d="M9 20h6M12 16v4"/></svg>`;
// Accepting a request (booking given) asks where the session happens; for an accepted booking it edits the details
function meetingDialog(bookingId, accepting) {
  const b = (state.bookings || []).find((row) => row.id === bookingId) || {};
  const mode = b.meeting_mode || "IN_PERSON";
  const html = `<div class="modal-backdrop" id="meeting-modal"><div class="modal"><button class="modal-close" id="meeting-close" aria-label="Close">×</button><h2>${x(accepting ? "Accept request" : "Meeting details")}</h2><p class="muted">${x("Tell the student where the session happens.")}</p><form id="meeting-form" novalidate><div class="meet-modes" role="radiogroup" aria-label="${x("How will you meet?")}"><label class="meet-mode"><input type="radio" name="meetingMode" value="IN_PERSON"${mode === "IN_PERSON" ? " checked" : ""}><span>${PIN_ICON}<b>${x("In person")}</b><small>${x("On campus or another place")}</small></span></label><label class="meet-mode"><input type="radio" name="meetingMode" value="ONLINE"${mode === "ONLINE" ? " checked" : ""}><span>${SCREEN_ICON}<b>${x("Online")}</b><small>Discord · Teams · Zoom</small></span></label></div><label class="meet-field" data-mode="IN_PERSON">${x("Where?")}<input name="meetingPlace" maxlength="150" value="${esc(b.meeting_place || "")}" placeholder="${esc(x("e.g. Library, study room 3"))}"></label><label class="meet-field" data-mode="ONLINE">${x("Meeting link")}<input name="meetingLink" type="url" maxlength="1000" dir="ltr" value="${esc(b.meeting_link || "")}" placeholder="https://zoom.us/j/…"><small class="link-check"></small></label><label>${x("Note for the student (optional)")}<textarea name="mentorNote" rows="3" maxlength="500" placeholder="${esc(x("e.g. Bring your lab sheet"))}">${esc(b.mentor_note || "")}</textarea></label><button class="btn btn-primary btn-block">${x(accepting ? "Accept request" : "Save details")}</button></form></div></div>`;
  document.body.insertAdjacentHTML("beforeend", html);
  const form = $("#meeting-form");
  const linkInput = form.querySelector('[name="meetingLink"]');
  const check = form.querySelector(".link-check");
  const chosen = () => form.querySelector('[name="meetingMode"]:checked').value;
  const showFields = () => form.querySelectorAll(".meet-field").forEach((f) => (f.hidden = f.dataset.mode !== chosen()));
  const checkLink = () => {
    const v = linkInput.value.trim();
    const service = meetingService(v);
    check.textContent = !v ? x("Discord, Microsoft Teams or Zoom link") : service ? `✓ ${service}` : x("Only Discord, Microsoft Teams or Zoom links");
    check.className = "link-check" + (!v ? "" : service ? " ok" : " bad");
  };
  form.querySelectorAll('[name="meetingMode"]').forEach((r) => (r.onchange = showFields));
  linkInput.oninput = checkLink;
  showFields();
  checkLink();
  $("#meeting-close").onclick = () => $("#meeting-modal").remove();
  form.onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(form));
    const details = {
      meetingMode: f.meetingMode,
      meetingPlace: f.meetingMode === "IN_PERSON" ? f.meetingPlace : null,
      meetingLink: f.meetingMode === "ONLINE" ? f.meetingLink : null,
      mentorNote: f.mentorNote,
    };
    try {
      if (accepting)
        await api(`/api/bookings/${bookingId}`, { method: "PATCH", body: JSON.stringify({ decision: "ACCEPTED", ...details }) });
      else await api(`/api/bookings/${bookingId}/meeting`, { method: "PATCH", body: JSON.stringify(details) });
      $("#meeting-modal").remove();
      toast(x(accepting ? "Booking updated" : "Meeting details saved"));
      renderDashboard("bookings");
    } catch (err) {
      toast(err.message);
    }
  };
}
// ---- Ratings: shown on the session to both sides, and as public reviews on the mentor's card ----
function starText(score) {
  const n = Math.max(0, Math.min(5, Math.round(Number(score) || 0)));
  return "★".repeat(n) + "☆".repeat(5 - n);
}
function reviewCount(n) {
  return `${n} ${x(Number(n) === 1 ? "review" : "reviews")}`;
}
// shown under the "Completed" status once the student has rated the session
function ratingCell(b) {
  if (!b.rating_score) return "";
  return `<div class="rated"><span class="stars" aria-label="${b.rating_score} / 5">${starText(b.rating_score)}</span>${b.rating_comment ? `<small dir="auto">${esc(b.rating_comment)}</small>` : ""}</div>`;
}
async function reviewsDialog(mentorId, name) {
  let rs;
  try {
    rs = await api(`/api/mentors/${mentorId}/reviews`);
  } catch (e) {
    toast(e.message);
    return;
  }
  const avg = rs.length ? rs.reduce((sum, r) => sum + Number(r.score), 0) / rs.length : 0;
  const rows =
    rs
      .map(
        (r) =>
          `<div class="review"><div class="review-top"><span class="stars" aria-label="${r.score} / 5">${starText(r.score)}</span><small>${esc(new Date(r.created_at).toLocaleDateString(dateLocale(), { day: "numeric", month: "short", year: "numeric" }))}</small></div>${r.comment ? `<p dir="auto">${esc(r.comment)}</p>` : `<p class="muted">${x("No comment")}</p>`}<small class="review-course">${esc(r.course_code)} · ${esc(courseTitle(r.course_name, r.course_name_ar))}</small></div>`,
      )
      .join("") || `<div class="empty-state">${x("No reviews yet")}</div>`;
  const html = `<div class="modal-backdrop" id="reviews-modal"><div class="modal"><button class="modal-close" id="reviews-close" aria-label="Close">×</button><h2>${x("Reviews")}</h2><p class="muted">${esc(name || "")}</p>${rs.length ? `<div class="review-summary"><b>${avg.toFixed(1)}</b><div><span class="stars">${starText(avg)}</span><small>${reviewCount(rs.length)}</small></div></div>` : ""}<div class="review-list">${rows}</div><p class="review-privacy">${x("Reviews are shown without student names.")}</p></div></div>`;
  document.body.insertAdjacentHTML("beforeend", html);
  $("#reviews-close").onclick = () => $("#reviews-modal").remove();
}
function ratingDialog(bookingId) {
  const html = `<div class="modal-backdrop" id="rating-modal"><div class="modal"><button class="modal-close" id="rating-close" aria-label="Close">×</button><h2>${x("Rate this session")}</h2><form id="rating-form"><label>${x("Score")}<select name="score" required><option value="5">★★★★★ (5)</option><option value="4">★★★★ (4)</option><option value="3">★★★ (3)</option><option value="2">★★ (2)</option><option value="1">★ (1)</option></select></label><label>${x("Optional feedback")}<textarea name="comment" rows="3" maxlength="1000"></textarea></label><button class="btn btn-primary btn-block">${x("Submit rating")}</button></form></div></div>`;
  document.body.insertAdjacentHTML("beforeend", html);
  $("#rating-close").onclick = () => $("#rating-modal").remove();
  $("#rating-form").onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    try {
      await api("/api/ratings", {
        method: "POST",
        body: JSON.stringify({ bookingId, score: +f.score, comment: f.comment }),
      });
      $("#rating-modal").remove();
      toast(x("Thanks for your feedback"));
      renderDashboard("bookings");
    } catch (err) {
      toast(err.message);
    }
  };
}
async function notificationsDialog() {
  try {
    const ns = await api("/api/notifications");
    const rows =
      ns
        .map(
          (n) =>
            `<div class="resource-row"><div class="resource-info"><b>${esc(x(n.message))}</b><small>${esc(fmtDateTime(n.created_at))}</small></div>${n.read_at ? "" : `<span class="pill pending">${x("NEW")}</span>`}</div>`,
        )
        .join("") || `<div class="empty-state">${x("No notifications")}</div>`;
    document.body.insertAdjacentHTML(
      "beforeend",
      `<div class="modal-backdrop" id="notify-modal"><div class="modal"><button class="modal-close" id="notify-close" aria-label="Close">×</button><h2>${x("Notifications")}</h2>${rows}</div></div>`,
    );
    $("#notify-close").onclick = () => $("#notify-modal").remove();
    ns.forEach((n) => {
      if (!n.read_at) api(`/api/notifications/${n.id}/read`, { method: "PATCH" }).catch(() => {});
    });
  } catch (e) {
    toast(e.message);
  }
}
function toast(m) {
  const t = $("#toast");
  t.textContent = m;
  t.classList.remove("hidden");
  clearTimeout(window.toastTimer);
  window.toastTimer = setTimeout(() => t.classList.add("hidden"), 3200);
}
async function api(url, opts = {}) {
  const method = (opts.method || "GET").toUpperCase();
  const headers = {
    ...(opts.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
    ...(opts.headers || {}),
  };
  if (method !== "GET" && method !== "HEAD") headers["X-XSRF-TOKEN"] = csrf();
  const r = await fetch(url, { ...opts, headers, credentials: "same-origin" });
  let d = {};
  try {
    d = await r.json();
  } catch {}
  if (!r.ok) throw Error(errMsg(d, r.status));
  return d;
}
function openAuth(mode) {
  $("#auth-modal").classList.remove("hidden");
  renderAuth(mode);
}
function closeAuth() {
  $("#auth-modal").classList.add("hidden");
}
function renderAuth(mode) {
  const register = mode === "register";
  $("#auth-content").innerHTML =
    `<h2>${register ? (state.lang === "ar" ? "أنشئ حسابك" : "Create your account") : state.lang === "ar" ? "مرحبًا بعودتك" : "Welcome back"}</h2><p class="muted">${register ? (state.lang === "ar" ? "انضم إلى مجتمع UQU Hub الأكاديمي" : "Join the UQU Hub academic community") : state.lang === "ar" ? "سجّل الدخول للمتابعة إلى حسابك" : "Sign in to continue to your account"}</p><form id="auth-form">${register ? `<label>${state.lang === "ar" ? "الاسم الكامل" : "Full name"}<input name="fullName" required maxlength="120" placeholder="${state.lang === "ar" ? "اسمك" : "Your name"}"></label>` : ""}<label>${state.lang === "ar" ? "البريد الجامعي" : "University email"}<input name="email" type="email" required placeholder="name@uqu.edu.sa"></label><label>${state.lang === "ar" ? "كلمة المرور" : "Password"}<input name="password" type="password" required minlength="8" placeholder="••••••••"></label>${register ? `<label>${state.lang === "ar" ? "نوع الحساب" : "Account type"}<select name="role"><option value="STUDENT">${state.lang === "ar" ? "طالب" : "Student"}</option><option value="MENTOR">${state.lang === "ar" ? "مرشد (يتطلب موافقة الإدارة)" : "Mentor (admin approval required)"}</option></select></label>` : ""}<button class="btn btn-primary btn-block" type="submit">${register ? (state.lang === "ar" ? "إنشاء الحساب" : "Create account") : state.lang === "ar" ? "تسجيل الدخول" : "Log in"}</button></form><p class="switch-auth">${register ? (state.lang === "ar" ? "لديك حساب؟" : "Already have an account?") : state.lang === "ar" ? "ليس لديك حساب؟" : "New to UQU Hub?"} <a href="#" id="switch-auth">${register ? tr("login") : tr("getStarted")}</a></p>`;
  $("#auth-form").onsubmit = async (e) => {
    e.preventDefault();
    const v = Object.fromEntries(new FormData(e.target));
    try {
      if (register) {
        const out = await api("/api/auth/register", { method: "POST", body: JSON.stringify(v) });
        toast(x(out.message));
        renderAuth("login");
      } else {
        state.user = await api("/api/auth/login", { method: "POST", body: JSON.stringify(v) });
        closeAuth();
        showWorkspace();
      }
    } catch (err) {
      toast(err.message);
    }
  };
  $("#switch-auth").onclick = (e) => {
    e.preventDefault();
    renderAuth(register ? "login" : "register");
  };
}
function showWorkspace() {
  $("#main-content").classList.add("hidden");
  $("#workspace").classList.remove("hidden");
  $("#top-nav").classList.add("hidden");
  $("#login-open").classList.add("hidden");
  $("#register-open").classList.add("hidden");
  $("#user-menu").classList.remove("hidden");
  $("#user-menu").textContent = state.user.full_name?.[0] || "U";
  renderDashboard();
}
function workspaceHeader(title, sub) {
  return `<div class="dash-head"><div><span class="eyebrow">UQU HUB / ${state.user.role}</span><h1>${title}</h1><p>${sub}</p></div><div class="head-actions"><button class="btn btn-ghost" id="notify-toggle">♢ ${state.lang === "ar" ? "الإشعارات" : "Notifications"}</button><button class="btn btn-ghost" id="logout">${state.lang === "ar" ? "تسجيل الخروج" : "Log out"} ↗</button></div></div>`;
}
function nav() {
  return `<aside class="side-nav"><div class="side-user"><div class="avatar">${(state.user.full_name || "U")[0]}</div><div><b>${esc(state.user.full_name)}</b><small>${x(state.user.role)}</small></div></div><button class="side-link active" data-view="overview">◫ ${state.lang === "ar" ? "نظرة عامة" : "Overview"}</button>${state.user.role === "ADMIN" ? `<button class="side-link" data-view="admin">♙ ${state.lang === "ar" ? "الإدارة" : "Administration"}</button><button class="side-link" data-view="bookings">▣ ${state.lang === "ar" ? "كل الحجوزات" : "All bookings"}</button><button class="side-link" data-view="resources">▤ ${state.lang === "ar" ? "المصادر" : "Resources"}</button>` : `<button class="side-link" data-view="mentors">♧ ${state.lang === "ar" ? "المرشدون" : "Find mentors"}</button><button class="side-link" data-view="bookings">▣ ${state.lang === "ar" ? "الحجوزات" : "My bookings"}</button><button class="side-link" data-view="resources">▤ ${state.lang === "ar" ? "المصادر" : "Resources"}</button>${state.user.role === "MENTOR" ? `<button class="side-link" data-view="mentor">✧ ${state.lang === "ar" ? "ملفي ومواعيدي" : "My mentor profile"}</button>` : ""}`}</aside>`;
}
function esc(s) {
  return String(s ?? "").replace(
    /[&<>"']/g,
    (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c],
  );
}
async function renderDashboard(view = "overview") {
  const w = $("#workspace");
  w.innerHTML = `${nav()}<div class="dash-main" id="dash-main"><div class="loading">${x("Loading your workspace…")}</div></div>`;
  document.querySelectorAll(".side-link").forEach((b) => {
    b.classList.toggle("active", b.dataset.view === view);
    b.onclick = () => renderDashboard(b.dataset.view);
  });
  const main = $("#dash-main");
  try {
    if (view === "overview") main.innerHTML = await overview();
    if (view === "mentors") main.innerHTML = await mentorsView();
    if (view === "bookings") main.innerHTML = await bookingsView();
    if (view === "resources") main.innerHTML = await resourcesView();
    if (view === "mentor") main.innerHTML = await mentorView();
    if (view === "admin") main.innerHTML = await adminView();
    bindView(view);
    $("#logout").onclick = async () => {
      await fetch("/api/auth/logout", {
        method: "POST",
        headers: { "X-XSRF-TOKEN": csrf() },
        credentials: "same-origin",
      });
      location.reload();
    };
    $("#notify-toggle").onclick = notificationsDialog;
  } catch (e) {
    main.innerHTML = `<div class="empty-state"><h2>${x("Something went wrong")}</h2><p>${esc(e.message)}</p></div>`;
  }
}
async function overview() {
  const [courses, bookings] = await Promise.all([api("/api/courses"), api("/api/bookings").catch(() => [])]);
  state.courses = courses;
  state.bookings = bookings;
  return `${workspaceHeader(state.lang === "ar" ? "مرحبًا، " + state.user.full_name : "Welcome, " + state.user.full_name, state.lang === "ar" ? "هذه مساحتك الأكاديمية في UQU Hub." : "Here is your academic space at UQU Hub.")}<div class="metric-grid"><div class="metric"><span>${state.lang === "ar" ? "المقررات" : "Courses"}</span><b>${courses.length}</b><small>${state.lang === "ar" ? "مقررات متاحة" : "Available courses"}</small></div><div class="metric"><span>${state.user.role === "ADMIN" ? x("All bookings") : state.lang === "ar" ? "حجوزاتي" : "My bookings"}</span><b>${bookings.length}</b><small>${state.user.role === "ADMIN" ? x("On the platform") : state.lang === "ar" ? "كل الجلسات" : "All sessions"}</small></div><div class="metric"><span>${state.lang === "ar" ? "نوع الحساب" : "Account type"}</span><b class="metric-word">${x(state.user.role)}</b><small>${state.lang === "ar" ? "حالة الحساب" : "Account status"}: ${state.user.account_status}</small></div></div><div class="panel"><div class="panel-title"><div><h2>${state.lang === "ar" ? "ابدأ من هنا" : "Get started"}</h2><p>${state.lang === "ar" ? "اختر ما تريد القيام به" : "Choose what you would like to do next."}</p></div></div><div class="quick-grid">${state.user.role === "ADMIN" ? `<button data-go="admin"><span>♙</span><b>${x("Administration")}</b><small>${x("Accounts and approvals")}</small></button><button data-go="bookings"><span>▣</span><b>${x("All bookings")}</b><small>${x("Sessions between students and mentors")}</small></button>` : `<button data-go="mentors"><span>♧</span><b>${state.lang === "ar" ? "اعثر على مرشد" : "Find a mentor"}</b><small>${state.lang === "ar" ? "ابحث حسب المقرر" : "Browse by course"}</small></button><button data-go="bookings"><span>▣</span><b>${state.lang === "ar" ? "تابع حجوزاتك" : "Track bookings"}</b><small>${state.lang === "ar" ? "حالة جلساتك" : "Your session status"}</small></button>`}<button data-go="resources"><span>▤</span><b>${state.lang === "ar" ? "تصفح المصادر" : "Explore resources"}</b><small>${state.lang === "ar" ? "ملخصات وملفات" : "Notes and files"}</small></button></div></div><div class="panel"><div class="panel-title"><div><h2>${state.lang === "ar" ? "المقررات المتاحة" : "Available courses"}</h2><p>${state.lang === "ar" ? "المقررات المسجلة في المنصة" : "Courses listed on the platform"}</p></div></div><div class="course-chips">${courses.map((c) => `<span>${esc(c.course_code)} · ${esc(state.lang === "ar" && c.name_ar ? c.name_ar : c.name)}</span>`).join("")}</div></div>`;
}
async function mentorsView() {
  const [ms, cs] = await Promise.all([api("/api/mentors"), api("/api/courses")]);
  state.courses = cs;
  state.mentors = ms;
  return `${workspaceHeader(state.lang === "ar" ? "ابحث عن مرشد" : "Find a mentor", state.lang === "ar" ? "اعثر على زميل يساعدك في المقرر الذي تدرسه." : "Connect with a peer who can help with your course.")}<div class="filter-row"><input id="mentor-search" placeholder="${state.lang === "ar" ? "ابحث باسم المرشد" : "Search by mentor name"}"><select id="course-filter"><option value="">${state.lang === "ar" ? "كل المقررات" : "All courses"}</option>${cs.map((c) => `<option value="${c.id}">${esc(c.course_code)} · ${esc(courseTitle(c.name, c.name_ar))}</option>`).join("")}</select><button class="btn btn-primary" id="filter-mentors">${state.lang === "ar" ? "بحث" : "Search"}</button></div><div class="mentor-grid" id="mentor-results">${mentorCards(ms)}</div>`;
}
function mentorCards(ms) {
  return ms.length
    ? ms
        .map(
          (m) =>
            `<article class="mentor-card"><div class="mentor-top"><div class="mentor-avatar">${esc(m.full_name[0])}</div><span class="rating">${Number(m.average_rating) > 0 ? `★ ${Number(m.average_rating).toFixed(1)}` : x("New")}</span></div><h3>${esc(m.full_name)}</h3><p>${esc(m.bio || x("Peer mentor"))}</p><div class="course-chips">${(
              m.courses || ""
            )
              .split(",")
              .filter(Boolean)
              .map((x) => `<span>${esc(x)}</span>`)
              .join(
                "",
              )}</div><small>${m.completed_sessions || 0} ${x("completed sessions")}${Number(m.rating_count) > 0 ? ` · <button type="button" class="link-btn" data-reviews="${m.id}" data-name="${esc(m.full_name)}">${reviewCount(m.rating_count)}</button>` : ""}</small><button class="btn btn-primary btn-block" data-book-mentor="${m.id}">${state.lang === "ar" ? "عرض المواعيد" : "View availability"}</button></article>`,
        )
        .join("")
    : `<div class="empty-state"><h3>${state.lang === "ar" ? "لا يوجد مرشدون متاحون حاليًا" : "No mentors found yet"}</h3><p>${state.lang === "ar" ? "سيظهر المرشدون بعد اعتماد حساباتهم وإضافة مقرراتهم ومواعيدهم." : "Mentors appear here after approval and after they add courses and availability."}</p></div>`;
}
async function bookingDialog(mentorId) {
  const slots = await api(`/api/mentors/${mentorId}/slots`);
  const m = state.mentors.find((x) => x.id === mentorId);
  const available = slots.filter((s) => s.slot_status === "AVAILABLE");
  if (!available.length) {
    toast(x("No available time slots for this mentor"));
    return;
  }
  const allCourses = state.courses.length ? state.courses : await api("/api/courses");
  // Offer only the courses this mentor teaches; the server refuses any other course.
  const mentorCodes = String(m?.courses || "").split(",");
  const mentorCourses = allCourses.filter((course) => mentorCodes.includes(course.course_code));
  if (!mentorCourses.length) {
    toast(x("This mentor has not chosen any courses yet"));
    return;
  }
  const c = mentorCourses;
  const html = `<div class="modal-backdrop" id="booking-modal"><div class="modal"><button class="modal-close" id="booking-close">×</button><h2>${x("Request a session")}</h2><p class="muted">${esc(m?.full_name || "Mentor")}</p><form id="booking-form"><label>${x("Course")}<select name="courseId" required>${c.map((x) => `<option value="${x.id}">${esc(x.course_code)} · ${esc(courseTitle(x.name, x.name_ar))}</option>`).join("")}</select></label><label>${x("Available time")}<select name="slotId" required>${available.map((s) => `<option value="${s.id}">${fmtSlot(s.starts_at, s.ends_at)}</option>`).join("")}</select></label><label>${x("What do you need help with?")}<textarea name="topicNote" rows="3" maxlength="1000"></textarea></label><button class="btn btn-primary btn-block">${x("Send request")}</button></form></div></div>`;
  document.body.insertAdjacentHTML("beforeend", html);
  $("#booking-close").onclick = () => $("#booking-modal").remove();
  $("#booking-form").onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    try {
      await api("/api/bookings", {
        method: "POST",
        body: JSON.stringify({ mentorId, courseId: +f.courseId, slotId: +f.slotId, topicNote: f.topicNote }),
      });
      $("#booking-modal").remove();
      toast(x("Booking request sent"));
      renderDashboard("bookings");
    } catch (err) {
      toast(err.message);
    }
  };
}
async function bookingsView() {
  const bs = await api("/api/bookings");
  state.bookings = bs;
  if (state.user.role === "ADMIN") return adminBookingsView(bs);
  return `${workspaceHeader(state.lang === "ar" ? "حجوزاتي" : "My bookings", state.lang === "ar" ? "تابع طلبات الجلسات وحالتها." : "Keep track of your mentoring sessions and requests.")}<div class="panel"><div class="table-wrap"><table><thead><tr><th>${x("Course")}</th><th>${x(state.user.role === "MENTOR" ? "Student" : "Mentor")}</th><th>${x("Date")}</th><th>${x("Topic")}</th><th>${x("Meeting")}</th><th>${x("Status")}</th><th>${x("Action")}</th></tr></thead><tbody>${bs.map((b) => `<tr><td class="wrap">${esc(b.course_code)} · ${esc(courseTitle(b.course_name, b.course_name_ar))}</td><td>${esc(state.user.role === "MENTOR" ? b.student_name : b.mentor_name)}</td><td>${slotCell(b.starts_at, b.ends_at)}</td><td class="wrap" dir="auto">${esc(b.topic_note || "—")}</td><td>${meetingCell(b)}</td><td><span class="pill ${b.booking_status.toLowerCase()}">${x(b.booking_status)}</span>${ratingCell(b)}</td><td>${state.user.role === "MENTOR" && b.booking_status === "PENDING" ? `<button class="mini-action" data-accept="${b.id}">${x("Accept")}</button><button class="mini-action danger" data-decision="REJECTED" data-id="${b.id}">${x("Reject")}</button>` : state.user.role === "MENTOR" && b.booking_status === "ACCEPTED" ? `<button class="mini-action" data-meeting="${b.id}">${x("Meeting details")}</button><button class="mini-action" data-complete="${b.id}">${x("Complete")}</button>` : state.user.role === "STUDENT" && ["PENDING", "ACCEPTED"].includes(b.booking_status) ? `<button class="mini-action danger" data-cancel="${b.id}">${x("Cancel")}</button>` : state.user.role === "STUDENT" && b.booking_status === "COMPLETED" && !b.rating_score ? `<button class="mini-action" data-rate="${b.id}">${x("Rate")}</button>` : "—"}</td></tr>`).join("") || `<tr><td colspan="7">${x("No bookings yet.")}</td></tr>`}</tbody></table></div></div>`;
}
// The admin follows every booking between students and mentors (read only), with a status filter and a name search
const BOOKING_STATUSES = ["PENDING", "ACCEPTED", "COMPLETED", "CANCELLED", "REJECTED"];
function adminBookingsView(bs) {
  const count = (st) => bs.filter((b) => b.booking_status === st).length;
  const chips = BOOKING_STATUSES.map((st) => `<span class="pill ${st.toLowerCase()}">${x(st)} · ${count(st)}</span>`).join("");
  const rows = bs
    .map(
      (b) =>
        `<tr data-status="${b.booking_status}" data-names="${esc(`${b.student_name} ${b.mentor_name}`.toLowerCase())}"><td class="wrap">${esc(b.course_code)} · ${esc(courseTitle(b.course_name, b.course_name_ar))}</td><td>${esc(b.student_name)}</td><td>${esc(b.mentor_name)}</td><td>${slotCell(b.starts_at, b.ends_at)}</td><td class="wrap" dir="auto">${esc(b.topic_note || "—")}</td><td>${meetingCell(b)}</td><td><span class="pill ${b.booking_status.toLowerCase()}">${x(b.booking_status)}</span>${ratingCell(b)}</td></tr>`,
    )
    .join("");
  return `${workspaceHeader(x("All bookings"), x("Follow every session between students and mentors."))}<div class="status-summary">${chips}</div><div class="filter-row"><input id="bk-search" placeholder="${esc(x("Search by student or mentor"))}"><select id="bk-status"><option value="">${x("All statuses")}</option>${BOOKING_STATUSES.map((st) => `<option value="${st}">${x(st)}</option>`).join("")}</select></div><div class="panel"><div class="table-wrap"><table><thead><tr><th>${x("Course")}</th><th>${x("Student")}</th><th>${x("Mentor")}</th><th>${x("Date")}</th><th>${x("Topic")}</th><th>${x("Meeting")}</th><th>${x("Status")}</th></tr></thead><tbody id="bk-rows">${rows}<tr id="bk-empty"${bs.length ? " hidden" : ""}><td colspan="7">${x(bs.length ? "No bookings match this filter." : "No bookings yet.")}</td></tr></tbody></table></div></div>`;
}
function bindAdminBookings() {
  const search = $("#bk-search");
  const status = $("#bk-status");
  if (!search || !status) return;
  const apply = () => {
    const q = search.value.trim().toLowerCase();
    let shown = 0;
    document.querySelectorAll("#bk-rows tr[data-status]").forEach((tr) => {
      const ok = (!status.value || tr.dataset.status === status.value) && (!q || tr.dataset.names.includes(q));
      tr.hidden = !ok;
      if (ok) shown++;
    });
    const empty = $("#bk-empty");
    empty.hidden = shown > 0;
    empty.querySelector("td").textContent = x(document.querySelectorAll("#bk-rows tr[data-status]").length ? "No bookings match this filter." : "No bookings yet.");
  };
  search.oninput = apply;
  status.onchange = apply;
}
const RESOURCE_TYPES = { LECTURE: "Lecture", LAB: "Lab", SUMMARY: "Summary", PRACTICE: "Practice questions", OTHER: "Other" };
function typeOptions() {
  return Object.entries(RESOURCE_TYPES)
    .map(([value, label]) => `<option value="${value}">${x(label)}</option>`)
    .join("");
}
function resourceRows(rs) {
  return (
    rs
      .map(
        (r) =>
          `<div class="resource-row"><div class="file-icon">${esc(fileType(r.original_file_name))}</div><div class="resource-info"><b>${esc(r.title)} <span class="type-tag">${esc(x(RESOURCE_TYPES[r.category] || "Other"))}</span></b><small>${esc(r.course_code)} · ${esc(courseTitle(r.course_name, r.course_name_ar))} · ${esc(r.uploader)} · ${(r.file_size / 1024).toFixed(0)} KB</small></div>${canPreview(r.original_file_name) ? `<a class="btn btn-ghost" href="/api/resources/${r.id}/view" target="_blank" rel="noopener">${x("View")}</a>` : ""}<a class="btn btn-ghost" href="/api/resources/${r.id}/download">${x("Download ↓")}</a>${state.user?.role === "ADMIN" ? `<button class="mini-action danger" data-moderate="${r.id}" data-status="REMOVED" data-back="resources">${x("Remove")}</button>` : ""}</div>`,
      )
      .join("") || `<div class="empty-state">${x(state.resources.length ? "No resources match these filters." : "No approved resources yet.")}</div>`
  );
}
async function resourcesView() {
  const [rs, cs] = await Promise.all([api("/api/resources"), api("/api/courses")]);
  state.resources = rs;
  state.courses = cs;
  const canUpload = state.user?.role === "MENTOR";
  return `${workspaceHeader(state.lang === "ar" ? "المصادر الأكاديمية" : "Academic resources", state.lang === "ar" ? "تصفح الملفات التعليمية المنشورة." : "Browse approved academic files.")}<div class="panel"><div class="panel-title"><div><h2>${x("Approved resources")}</h2><p>${x("Files shared by approved mentors")}</p></div>${canUpload ? `<button class="btn btn-primary" id="upload-open">${x("＋ Upload resource")}</button>` : ""}</div><div class="filter-row"><select id="resource-course"><option value="">${x("All courses")}</option>${cs.map((c) => `<option value="${c.id}">${esc(c.course_code)} · ${esc(courseTitle(c.name, c.name_ar))}</option>`).join("")}</select><select id="resource-type"><option value="">${x("All types")}</option>${typeOptions()}</select></div><div class="resource-list" id="resource-list">${resourceRows(rs)}</div></div>${canUpload ? `<div class="panel upload-panel hidden" id="upload-panel"><h2>${x("Upload a resource")}</h2><form id="upload-form"><label>${x("Title")}<input name="title" required maxlength="180"></label><label>${x("Course")}<select name="courseId">${cs.map((c) => `<option value="${c.id}">${esc(c.course_code)} · ${esc(courseTitle(c.name, c.name_ar))}</option>`).join("")}</select></label><label>${x("Type")}<select name="category" required>${typeOptions()}</select></label><label>${x("Description")}<textarea name="description" rows="2"></textarea></label><label>${x("File (PDF, DOCX, PPTX, TXT, PNG, JPG — max 10 MB)")}<input type="file" name="file" required accept=".pdf,.docx,.pptx,.txt,.png,.jpg,.jpeg"></label><button class="btn btn-primary">${x("Submit for review")}</button></form></div>` : ""}`;
}
async function mentorView() {
  const [slots, cs, profile] = await Promise.all([
    api("/api/mentors/me/slots"),
    api("/api/courses"),
    api("/api/mentors/me"),
  ]);
  return `${workspaceHeader(state.lang === "ar" ? "الملف الشخصي والمواعيد" : "Mentor profile & availability", state.lang === "ar" ? "أدر ملفك ومقرراتك ومواعيدك المتاحة." : "Manage your profile, courses, and available sessions.")}<div class="panel"><h2>${x("Profile")}</h2><form id="mentor-profile"><label>${x("Short bio")}<textarea name="bio" maxlength="1000" rows="3">${esc(profile.bio || "")}</textarea></label><label>${x("Academic year")}<input name="academicYear" type="number" min="1" max="6" value="${profile.academic_year || 2}"></label><label>${x("Courses you mentor")}<select name="courseIds" multiple size="8">${cs
    .map(
      (c) =>
        `<option value="${c.id}" ${
          String(profile.course_ids || "")
            .split(",")
            .includes(String(c.id))
            ? "selected"
            : ""
        }>${esc(c.course_code)} · ${esc(courseTitle(c.name, c.name_ar))}</option>`,
    )
    .join(
      "",
    )}</select></label><button class="btn btn-primary">${x("Save profile")}</button></form></div><div class="panel"><h2>${x("Add availability")}</h2>${slotPicker(slots)}<div class="resource-list">${slots.map((s) => `<div class="resource-row"><div class="resource-info"><b>${fmtSlot(s.starts_at, s.ends_at)}</b><small>${x(s.slot_status)}</small></div>${s.slot_status === "AVAILABLE" ? `<button class="mini-action danger" data-delete-slot="${s.id}">${x("Remove")}</button>` : ""}</div>`).join("") || `<p class="muted">${x("No availability added.")}</p>`}</div></div>`;
}
async function adminView() {
  const [stats, users, mentors, res] = await Promise.all([
    api("/api/admin/stats"),
    api("/api/admin/users"),
    api("/api/admin/mentors/pending"),
    api("/api/admin/resources/pending"),
  ]);
  return `${workspaceHeader(x("Administration"), x("Review mentor applications, manage user accounts, and moderate resources."))}<div class="metric-grid">${Object.entries(
    stats,
  )
    .map(([k, v]) => `<div class="metric"><span>${x(k)}</span><b>${v}</b></div>`)
    .join(
      "",
    )}</div><div class="panel"><h2>${x("Create a user account")}</h2><form id="admin-create-user" class="inline-form"><label>${x("Full name")}<input name="fullName" required maxlength="120"></label><label>${x("UQU email")}<input name="email" type="email" required placeholder="name@uqu.edu.sa"></label><label>${x("Password")}<input name="password" type="password" required minlength="8" maxlength="72"></label><label>${x("Role")}<select name="role"><option value="STUDENT">${x("Student")}</option><option value="MENTOR">${x("Mentor")}</option></select></label><button class="btn btn-primary">${x("Create account")}</button></form><p class="muted">${x("Mentor accounts require admin approval before they can sign in.")}</p></div><div class="panel"><h2>${x("Pending mentor applications")}</h2>${mentors.map((m) => `<div class="resource-row"><div><b>${esc(m.full_name)}</b><small>${esc(m.university_email)} · ${esc(m.bio || "")}</small></div><button class="mini-action" data-approve="${m.id}">${x("Approve")}</button></div>`).join("") || `<p class="muted">${x("No pending mentors.")}</p>`}</div><div class="panel"><div class="panel-title"><div><h2>${x("Pending resources")}</h2></div>${res.length > 1 ? `<button class="mini-action" id="approve-all" data-ids="${res.map((r) => r.id).join(",")}">${x("Approve all")}</button>` : ""}</div>${res.map((r) => `<div class="resource-row"><div class="resource-info"><b>${esc(r.title)} <span class="type-tag">${esc(x(RESOURCE_TYPES[r.category] || "Other"))}</span></b><small>${esc(r.course_code)} · ${esc(courseTitle(r.course_name, r.course_name_ar))} · ${esc(r.original_file_name)}</small></div><a class="mini-action" href="/api/resources/${r.id}/view" target="_blank" rel="noopener">${x("View")}</a><button class="mini-action" data-moderate="${r.id}" data-status="APPROVED">${x("Approve")}</button><button class="mini-action danger" data-moderate="${r.id}" data-status="REMOVED">${x("Remove")}</button></div>`).join("") || `<p class="muted">${x("No pending resources.")}</p>`}</div><div class="panel"><h2>${x("User accounts")}</h2><div class="table-wrap"><table><thead><tr><th>${x("Name")}</th><th>${x("Email")}</th><th>${x("Role")}</th><th>${x("Status")}</th><th>${x("Actions")}</th></tr></thead><tbody>${users.map((u) => `<tr><td>${esc(u.full_name)}</td><td>${esc(u.university_email)}</td><td>${x(u.role)}</td><td>${x(u.account_status)}</td><td>${u.role !== "ADMIN" ? `${u.account_status === "PENDING" ? `<span class="muted">${x("Awaiting approval")}</span>` : `<button class="mini-action" data-user-status="${u.id}" data-status="${u.account_status === "ACTIVE" ? "SUSPENDED" : "ACTIVE"}">${x(u.account_status === "ACTIVE" ? "Suspend" : "Activate")}</button>`} <button class="mini-action danger" data-delete-user="${u.id}" data-user-name="${esc(u.full_name)}">${x("Delete")}</button>` : x("Protected")}</td></tr>`).join("")}</tbody></table></div></div>`;
}
function bindView(view) {
  if ($("#admin-create-user"))
    $("#admin-create-user").onsubmit = async (e) => {
      e.preventDefault();
      const f = Object.fromEntries(new FormData(e.target));
      try {
        const result = await api("/api/admin/users", { method: "POST", body: JSON.stringify(f) });
        toast(result.message);
        renderDashboard("admin");
      } catch (err) {
        toast(err.message);
      }
    };
  document.querySelectorAll("[data-delete-user]").forEach(
    (b) =>
      (b.onclick = async () => {
        if (
          !confirm(
            `Delete account for ${b.dataset.userName}? This hides the account and blocks future sign-in while preserving related records.`,
          )
        )
          return;
        try {
          await api(`/api/admin/users/${b.dataset.deleteUser}`, { method: "DELETE" });
          toast(x("Account deleted"));
          renderDashboard("admin");
        } catch (err) {
          toast(err.message);
        }
      }),
  );
  document.querySelectorAll("[data-go]").forEach((b) => (b.onclick = () => renderDashboard(b.dataset.go)));
  bindAdminBookings();
  document
    .querySelectorAll("[data-book-mentor]")
    .forEach((b) => (b.onclick = () => bookingDialog(+b.dataset.bookMentor)));
  if ($("#filter-mentors"))
    $("#filter-mentors").onclick = async () => {
      const q = $("#mentor-search").value,
        c = $("#course-filter").value;
      const ms = await api("/api/mentors?" + new URLSearchParams({ q, courseId: c }));
      $("#mentor-results").innerHTML = mentorCards(ms);
      bindView(view);
    };
  document.querySelectorAll("[data-decision]").forEach(
    (b) =>
      (b.onclick = async () => {
        try {
          await api(`/api/bookings/${b.dataset.id}`, {
            method: "PATCH",
            body: JSON.stringify({ decision: b.dataset.decision }),
          });
          toast(x("Booking updated"));
          renderDashboard("bookings");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
  document.querySelectorAll("[data-reviews]").forEach((b) => (b.onclick = () => reviewsDialog(+b.dataset.reviews, b.dataset.name)));
  document.querySelectorAll("[data-accept]").forEach((b) => (b.onclick = () => meetingDialog(+b.dataset.accept, true)));
  document.querySelectorAll("[data-meeting]").forEach((b) => (b.onclick = () => meetingDialog(+b.dataset.meeting, false)));
  document.querySelectorAll("[data-complete]").forEach(
    (b) =>
      (b.onclick = async () => {
        try {
          await api(`/api/bookings/${b.dataset.complete}/complete`, { method: "PATCH" });
          renderDashboard("bookings");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
  document.querySelectorAll("[data-cancel]").forEach(
    (b) =>
      (b.onclick = async () => {
        try {
          await api(`/api/bookings/${b.dataset.cancel}/cancel`, { method: "PATCH" });
          renderDashboard("bookings");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
  document.querySelectorAll("[data-rate]").forEach((b) => (b.onclick = () => ratingDialog(+b.dataset.rate)));
  if ($("#upload-open")) $("#upload-open").onclick = () => $("#upload-panel").classList.toggle("hidden");
  if ($("#resource-course")) {
    const filterResources = async () => {
      const params = new URLSearchParams();
      if ($("#resource-course").value) params.set("courseId", $("#resource-course").value);
      if ($("#resource-type").value) params.set("category", $("#resource-type").value);
      try {
        const rs = await api(`/api/resources?${params}`);
        $("#resource-list").innerHTML = resourceRows(rs);
        bindView(view);
      } catch (e) {
        toast(e.message);
      }
    };
    $("#resource-course").onchange = filterResources;
    $("#resource-type").onchange = filterResources;
  }
  if ($("#upload-form"))
    $("#upload-form").onsubmit = async (e) => {
      e.preventDefault();
      const f = new FormData(e.target);
      const data = new FormData();
      data.append("courseId", f.get("courseId"));
      data.append("title", f.get("title"));
      data.append("description", f.get("description"));
      data.append("category", f.get("category"));
      data.append("file", f.get("file"));
      try {
        const r = await fetch("/api/resources", {
          method: "POST",
          headers: { "X-XSRF-TOKEN": csrf() },
          body: data,
          credentials: "same-origin",
        });
        let res = {};
        try {
          res = await r.json();
        } catch {}
        if (!r.ok) throw Error(errMsg(res, r.status));
        toast(x(res.message));
        renderDashboard("resources");
      } catch (err) {
        toast(err.message);
      }
    };
  if ($("#mentor-profile"))
    $("#mentor-profile").onsubmit = async (e) => {
      e.preventDefault();
      const f = new FormData(e.target);
      try {
        await api("/api/mentors/me", {
          method: "PUT",
          body: JSON.stringify({
            bio: f.get("bio"),
            academicYear: +f.get("academicYear"),
            courseIds: [...e.target.courseIds.selectedOptions].map((o) => +o.value),
          }),
        });
        toast(x("Profile saved"));
      } catch (err) {
        toast(err.message);
      }
    };
  if ($("#slot-form")) {
    const sf = $("#slot-form");
    const taken = JSON.parse(sf.dataset.taken || "[]");
    const calBox = sf.querySelector(".cal");
    const sky = sf.querySelector(".sky");
    const [prev, next] = sf.querySelectorAll(".cal-nav .sp-arrow");
    const dayText = sf.querySelector(".sp-day");
    const hijriText = sf.querySelector(".sp-hijri");
    const rangeText = sf.querySelector(".sp-range");
    const warn = sf.querySelector(".sp-warn");
    const add = sf.querySelector(".sp-ticket .btn");
    const now = new Date();
    const firstMonth = now.getFullYear() * 12 + now.getMonth();
    const pick = { day: null, time: null, len: 60 };
    const view = { y: now.getFullYear(), m: now.getMonth() };
    const range = () => {
      if (!pick.time) return null;
      const s = new Date(`${pick.day}T${pick.time}:00`);
      return [s, new Date(s.getTime() + pick.len * 60000)];
    };
    const refresh = () => {
      const r = range();
      const clash = !!r && taken.some(([a, b]) => new Date(a) < r[1] && new Date(b) > r[0]);
      calBox.querySelectorAll(".cal-day").forEach((c) => c.setAttribute("aria-pressed", String(c.dataset.day === pick.day)));
      sf.querySelectorAll(".len-chip").forEach((c) => c.setAttribute("aria-pressed", String(+c.dataset.len === pick.len)));
      sky.querySelectorAll(".sky-cell").forEach((c) => {
        const t = new Date(`${pick.day}T${c.dataset.time}:00`);
        const inside = !!r && t >= r[0] && t < r[1];
        c.classList.toggle("pick", inside);
        c.classList.toggle("clash", inside && clash);
        c.classList.toggle("start", inside && c.dataset.time === pick.time);
        c.setAttribute("aria-pressed", String(c.dataset.time === pick.time));
      });
      const noon = new Date(`${pick.day}T12:00:00`);
      dayText.textContent = fmtFullDay(noon);
      hijriText.textContent = hijriLong(noon);
      rangeText.textContent = r ? `${fmtTime(r[0])} – ${fmtTime(r[1])}` : x("Tap a time on the timeline");
      warn.hidden = !clash;
      sf.classList.toggle("ready", !!r && !clash);
      add.disabled = !r || clash;
    };
    const showDay = (day) => {
      pick.day = day;
      pick.time = null;
      sky.innerHTML = skyCells(day, taken);
      const [rise, set] = sunTimes(day);
      sky.style.background = skyGradient(rise, set, getComputedStyle(sky).direction === "rtl" ? "to left" : "to right");
      sf.querySelector(".sun-note").innerHTML = `<i class="sun-dot"></i>${x("Sunrise")} <b>${esc(fmtTime(atHour(day, rise)))}</b><i class="sun-dot set"></i>${x("Sunset")} <b>${esc(fmtTime(atHour(day, set)))}</b><span>${x("in Makkah")}</span>`;
      const cells = [...sky.querySelectorAll(".sky-cell")];
      cells.forEach(
        (c) =>
          (c.onclick = () => {
            pick.time = c.dataset.time;
            refresh();
          }),
      );
      // on a narrow screen the timeline scrolls: open it at the first free time, and not before 7 am
      const scroller = sf.querySelector(".sky-scroll");
      scroller.scrollLeft = 0;
      if (sky.offsetWidth > scroller.clientWidth + 1) {
        const idx = Math.max(cells.findIndex((c) => !c.disabled), 14);
        const dir = getComputedStyle(scroller).direction === "rtl" ? -1 : 1;
        scroller.scrollLeft = dir * Math.max(0, (idx - 1) * (sky.scrollWidth / cells.length));
      }
      refresh();
    };
    const drawCal = () => {
      sf.querySelector(".cal-title").innerHTML = calTitle(view.y, view.m);
      calBox.innerHTML = calGrid(view.y, view.m, taken, pick.day);
      const month = view.y * 12 + view.m;
      prev.disabled = month <= firstMonth;
      next.disabled = month >= firstMonth + 5; // up to six months ahead
      calBox.querySelectorAll(".cal-day:not(:disabled)").forEach(
        (c) =>
          (c.onclick = () => {
            const [y, m] = c.dataset.day.split("-").map(Number);
            if (y !== view.y || m - 1 !== view.m) {
              // a day from the next month, shown at the end of the grid
              view.y = y;
              view.m = m - 1;
              showDay(c.dataset.day);
              drawCal();
            } else showDay(c.dataset.day);
          }),
      );
    };
    [prev, next].forEach(
      (b) =>
        (b.onclick = () => {
          const month = view.y * 12 + view.m + +b.dataset.month;
          view.y = Math.floor(month / 12);
          view.m = month % 12;
          drawCal();
        }),
    );
    sf.querySelectorAll(".len-chip").forEach(
      (c) =>
        (c.onclick = () => {
          pick.len = +c.dataset.len;
          refresh();
        }),
    );
    // late at night today has no free time left: start on tomorrow
    const start = new Date(now);
    if (now.getHours() * 60 + now.getMinutes() >= 23 * 60 + 30) start.setDate(start.getDate() + 1);
    view.y = start.getFullYear();
    view.m = start.getMonth();
    showDay(isoLocal(start).slice(0, 10));
    drawCal();
    sf.onsubmit = async (e) => {
      e.preventDefault();
      const r = range();
      if (!r) return;
      try {
        await api("/api/mentors/me/slots", {
          method: "POST",
          body: JSON.stringify({ startsAt: isoLocal(r[0]), endsAt: isoLocal(r[1]) }),
        });
        toast(x("Availability added"));
        renderDashboard("mentor");
      } catch (err) {
        toast(err.message);
      }
    };
  }
  document.querySelectorAll("[data-delete-slot]").forEach(
    (b) =>
      (b.onclick = async () => {
        try {
          await api(`/api/mentors/me/slots/${b.dataset.deleteSlot}`, { method: "DELETE" });
          renderDashboard("mentor");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
  document.querySelectorAll("[data-approve]").forEach(
    (b) =>
      (b.onclick = async () => {
        await api(`/api/admin/mentors/${b.dataset.approve}/approve`, { method: "PATCH" });
        renderDashboard("admin");
      }),
  );
  document.querySelectorAll("[data-moderate]").forEach(
    (b) =>
      (b.onclick = async () => {
        if (b.dataset.back && !confirm(x("Remove this resource?"))) return;
        try {
          await api(`/api/admin/resources/${b.dataset.moderate}?status=${b.dataset.status}`, {
            method: "PATCH",
          });
          renderDashboard(b.dataset.back || "admin");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
  if ($("#approve-all"))
    $("#approve-all").onclick = async (e) => {
      const ids = e.currentTarget.dataset.ids.split(",").map(Number);
      if (!confirm(x("Approve all pending resources?"))) return;
      try {
        const out = await api("/api/admin/resources/approve-all", { method: "PATCH", body: JSON.stringify({ ids }) });
        toast(x(out.message));
        renderDashboard("admin");
      } catch (err) {
        toast(err.message);
      }
    };
  document.querySelectorAll("[data-user-status]").forEach(
    (b) =>
      (b.onclick = async () => {
        try {
          await api(`/api/admin/users/${b.dataset.userStatus}/status?value=${b.dataset.status}`, {
            method: "PATCH",
          });
          renderDashboard("admin");
        } catch (e) {
          toast(e.message);
        }
      }),
  );
}
$("#lang-toggle").onclick = () => {
  state.lang = state.lang === "en" ? "ar" : "en";
  applyLang();
  if (state.user) renderDashboard();
};
["login-open"].forEach((id) => ($("#" + id).onclick = () => openAuth("login")));
["register-open", "hero-register", "how-register"].forEach(
  (id) => ($("#" + id).onclick = () => openAuth("register")),
);
$("#modal-close").onclick = closeAuth;
$("#auth-modal").onclick = (e) => {
  if (e.target.id === "auth-modal") closeAuth();
};
$("#user-menu").onclick = () => {
  if (confirm(x("Log out?")))
    fetch("/api/auth/logout", {
      method: "POST",
      headers: { "X-XSRF-TOKEN": csrf() },
      credentials: "same-origin",
    }).then(() => location.reload());
};
applyLang();
api("/api/auth/me")
  .then((u) => {
    state.user = u;
    showWorkspace();
  })
  .catch(() => {});
api("/api/health").catch(() => {});
