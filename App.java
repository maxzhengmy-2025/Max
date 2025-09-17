import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.Charset;

public class App {
    // In-memory stores (demo)
    static Map<String, Map<String, String>> users = new ConcurrentHashMap<>(); // username -> profile map
    static Map<String, List<String>> ratings = new ConcurrentHashMap<>(); // course -> list of "instructor|rating|comment"
    static List<String> internships = Arrays.asList(
        "Research Assistant (Local University) - 10 hrs/week",
        "Marketing Intern (Startup) - Remote, part-time",
        "Data Analyst Intern (Nonprofit) - summer"
    );
    static List<String> volunteering = Arrays.asList(
        "Community Tutoring Program - weekends",
        "Park Cleanup - monthly",
        "Senior Center Volunteer - weekdays"
    );

    public static void main(String[] args) throws Exception {
        int port = 8000;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        System.out.println("Server started at http://localhost:" + port);

        server.createContext("/", App::handleIndex);
        server.createContext("/courses", App::handleCourses);
        server.createContext("/rate", App::handleRate);
        server.createContext("/profile", App::handleProfile);
        server.createContext("/resume", App::handleResume);
        server.createContext("/colleges", App::handleColleges);
        server.createContext("/gpa", App::handleGpa);
        server.createContext("/internships", App::handleInternships);
        server.createContext("/volunteer", App::handleVolunteer);
        server.createContext("/tutoring", App::handleTutoring);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
    }

    // Helpers
    static void send(HttpExchange exch, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exch.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exch.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exch.getResponseBody()) {
            os.write(bytes);
        }
    }

    static Map<String, String> parseForm(InputStream is, String charset) throws IOException {
        String body = new String(is.readAllBytes(), charset == null ? StandardCharsets.UTF_8 : Charset.forName(charset));
        return parseQuery(body);
    }

    static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        try {
            String[] pairs = query.split("&");
            for (String p : pairs) {
                int idx = p.indexOf('=');
                String k = idx > 0 ? URLDecoder.decode(p.substring(0, idx), "UTF-8") : URLDecoder.decode(p, "UTF-8");
                String v = idx > 0 && p.length() > idx+1 ? URLDecoder.decode(p.substring(idx+1), "UTF-8") : "";
                map.put(k, v);
            }
        } catch (UnsupportedEncodingException e) {
            // ignore
        }
        return map;
    }

    static String header(String title) {
        return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<title>" + escapeHtml(title) + "</title>"
            + "<style>body{font-family:system-ui,Segoe UI,Roboto,Helvetica,Arial;max-width:900px;margin:20px auto;padding:10px}nav a{margin-right:12px} input,textarea,select{display:block;margin:6px 0;padding:6px;width:100%;max-width:600px} .card{border:1px solid #ddd;padding:12px;border-radius:8px;margin:8px 0}</style>"
            + "</head><body><nav>"
            + "<a href='/'>Home</a><a href='/courses'>AP Courses</a><a href='/colleges'>College Guide</a><a href='/gpa'>GPA Predictor</a><a href='/internships'>Internships</a>"
            + "<a href='/volunteer'>Volunteer</a><a href='/tutoring'>Tutoring</a><a href='/profile'>Profile</a><a href='/rate'>Rate Instructor</a>"
            + "</nav><hr>";
    }

    static String footer() {
        return "<hr><footer><small>Demo site — in-memory demo. Expand with DB, auth, templates.</small></footer></body></html>";
    }

    static String escapeHtml(String s) {
        if (s==null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }

    // Handlers

    static void handleIndex(HttpExchange exch) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(header("High School Resources Hub"));
        sb.append("<h1>High School Resources Hub (Demo)</h1>");
        sb.append("<p>Central place for AP intros, college guides, internships, tutoring, GPA predictor, resume generator and more.</p>");
        sb.append("<div class='card'><h3>Quick Links</h3><ul>"
            + "<li><a href='/courses'>AP Courses Intro</a></li>"
            + "<li><a href='/colleges'>College Selection Guide</a></li>"
            + "<li><a href='/gpa'>GPA Predictor</a></li>"
            + "<li><a href='/resume'>Resume Builder</a></li>"
            + "<li><a href='/tutoring'>Peer Tutoring</a></li>"
            + "</ul></div>");
        sb.append("<div class='card'><h3>Anxiety Relief</h3><p>Short breathing exercise: breathe in 4s, hold 4s, breathe out 6s. Repeat 4 times. <br>Read short campus adaptation tips in /courses.</p></div>");
        sb.append(footer());
        send(exch,200,sb.toString());
    }

    static void handleCourses(HttpExchange exch) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(header("AP Course Introductions"));
        sb.append("<h1>AP Course Briefs</h1>");
        sb.append("<p>This page gives short intros to common AP courses (useful for course selection).</p>");
        sb.append("<div class='card'><h3>AP Calculus BC</h3><p>Content: differential & integral calculus, sequences & series. Good if you like math and want college credit.</p></div>");
        sb.append("<div class='card'><h3>AP Physics 1 / 2</h3><p>Algebra-based physics topics. Good for engineering/physics interests.</p></div>");
        sb.append("<div class='card'><h3>AP Computer Science A</h3><p>Java-focused programming; helpful for CS pathway.</p></div>");
        sb.append("<div class='card'><h3>AP Micro/Macro Economics</h3><p>Intro to economic thinking; good for business & econ majors.</p></div>");
        sb.append("<p>Tip: pick APs that align with intended major + you can handle workload.</p>");
        sb.append(footer());
        send(exch,200,sb.toString());
    }

    static void handleRate(HttpExchange exch) throws IOException {
        String method = exch.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            StringBuilder sb = new StringBuilder();
            sb.append(header("Rate My Instructor - High School"));
            sb.append("<h1>Rate an Instructor</h1>");
            sb.append("<form method='POST' action='/rate'>"
                + "<label>Course name<input name='course' placeholder='e.g., AP Calculus BC'></label>"
                + "<label>Instructor name<input name='instructor' placeholder='e.g., Mr. Smith'></label>"
                + "<label>Rating (1-5)<select name='rating'><option>5</option><option>4</option><option>3</option><option>2</option><option>1</option></select></label>"
                + "<label>Comment<textarea name='comment' rows='3'></textarea></label>"
                + "<input type='submit' value='Submit Rating'>"
                + "</form>");
            sb.append("<h3>Recent Ratings</h3>");
            ratings.forEach((course, list) -> {
                sb.append("<div class='card'><strong>"+escapeHtml(course)+"</strong><ul>");
                for (String entry : list) {
                    String[] parts = entry.split("\\|",-1);
                    sb.append("<li><em>"+escapeHtml(parts[0])+"</em> — "+escapeHtml(parts[1])+"/5: "+escapeHtml(parts[2])+"</li>");
                }
                sb.append("</ul></div>");
            });
            sb.append(footer());
            send(exch,200,sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String,String> data = parseForm(exch.getRequestBody(), "UTF-8");
            String course = data.getOrDefault("course","Unknown Course");
            String instructor = data.getOrDefault("instructor","Unknown Instructor");
            String rating = data.getOrDefault("rating","5");
            String comment = data.getOrDefault("comment","");
            ratings.computeIfAbsent(course, k->Collections.synchronizedList(new ArrayList<>())).add(instructor + "|" + rating + "|" + comment);
            // redirect
            exch.getResponseHeaders().set("Location", "/rate");
            exch.sendResponseHeaders(302, -1);
            exch.close();
        } else {
            exch.sendResponseHeaders(405, -1);
            exch.close();
        }
    }

    static void handleProfile(HttpExchange exch) throws IOException {
        String method = exch.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            Map<String,String> query = parseQuery(exch.getRequestURI().getQuery());
            String user = query.getOrDefault("user", "");
            StringBuilder sb = new StringBuilder();
            sb.append(header("User Profile"));
            sb.append("<h1>User Profile</h1>");
            sb.append("<form method='POST' action='/profile'>"
                + "<label>Username<input name='username' placeholder='unique id' value='"+escapeHtml(user)+"'></label>"
                + "<label>Full name<input name='fullname'></label>"
                + "<label>LinkedIn URL<input name='linkedin' placeholder='https://www.linkedin.com/in/...'></label>"
                + "<label>Short bio<textarea name='bio' rows='3'></textarea></label>"
                + "<input type='submit' value='Save Profile'></form>");
            if (!user.isEmpty() && users.containsKey(user)) {
                Map<String,String> p = users.get(user);
                sb.append("<h3>Profile: "+escapeHtml(user)+"</h3>");
                sb.append("<div class='card'><p><strong>Name:</strong> "+escapeHtml(p.getOrDefault("fullname",""))+"</p>");
                sb.append("<p><strong>LinkedIn:</strong> <a href='"+escapeHtml(p.getOrDefault("linkedin","#"))+"'>"+escapeHtml(p.getOrDefault("linkedin",""))+"</a></p>");
                sb.append("<p><strong>Bio:</strong> "+escapeHtml(p.getOrDefault("bio",""))+"</p></div>");
            }
            sb.append("<p>To view profile: visit /profile?user=username</p>");
            sb.append(footer());
            send(exch,200,sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String,String> data = parseForm(exch.getRequestBody(), "UTF-8");
            String username = data.getOrDefault("username", "anon");
            Map<String,String> p = new HashMap<>();
            p.put("fullname", data.getOrDefault("fullname",""));
            p.put("linkedin", data.getOrDefault("linkedin",""));
            p.put("bio", data.getOrDefault("bio",""));
            users.put(username,p);
            exch.getResponseHeaders().set("Location", "/profile?user=" + URLEncoder.encode(username, "UTF-8"));
            exch.sendResponseHeaders(302,-1);
            exch.close();
        } else {
            exch.sendResponseHeaders(405,-1);
            exch.close();
        }
    }

    static void handleResume(HttpExchange exch) throws IOException {
        String method = exch.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            StringBuilder sb = new StringBuilder();
            sb.append(header("Resume Auto-Generator"));
            sb.append("<h1>Resume Auto-Generator (basic)</h1>");
            sb.append("<form method='POST' action='/resume'>"
                + "<label>Full name<input name='name'></label>"
                + "<label>Email<input name='email'></label>"
                + "<label>Phone<input name='phone'></label>"
                + "<label>Education (e.g., High School name and years)<input name='education'></label>"
                + "<label>Key skills (comma-separated)<input name='skills'></label>"
                + "<label>Experience / Activities (one per line)<textarea name='experience' rows='6'></textarea></label>"
                + "<input type='submit' value='Generate Resume'></form>");
            sb.append("<p>Submits to server and returns a quick text resume you can copy-paste.</p>");
            sb.append(footer());
            send(exch,200,sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String,String> data = parseForm(exch.getRequestBody(), "UTF-8");
            String name = data.getOrDefault("name","");
            String email = data.getOrDefault("email","");
            String phone = data.getOrDefault("phone","");
            String education = data.getOrDefault("education","");
            String skills = data.getOrDefault("skills","");
            String experience = data.getOrDefault("experience","");
            StringBuilder resume = new StringBuilder();
            resume.append(header("Generated Resume for " + name));
            resume.append("<h1>" + escapeHtml(name) + "</h1>");
            resume.append("<p>" + escapeHtml(email) + " | " + escapeHtml(phone) + "</p>");
            resume.append("<h3>Education</h3><p>" + escapeHtml(education) + "</p>");
            resume.append("<h3>Skills</h3><p>" + escapeHtml(skills) + "</p>");
            resume.append("<h3>Experience & Activities</h3><ul>");
            for (String line : experience.split("\\r?\\n")) {
                if (!line.trim().isEmpty()) resume.append("<li>" + escapeHtml(line.trim()) + "</li>");
            }
            resume.append("</ul>");
            resume.append("<p><em>Tip:</em> adapt bullet points to show impact (numbers where possible).</p>");
            resume.append(footer());
            send(exch,200,resume.toString());
        } else {
            exch.sendResponseHeaders(405,-1);
            exch.close();
        }
    }

    static void handleColleges(HttpExchange exch) throws IOException {
        // This is a demo page that suggests where to add Niche / QS / US News data
        StringBuilder sb = new StringBuilder();
        sb.append(header("College Selection Guide"));
        sb.append("<h1>College Selection Guide (demo)</h1>");
        sb.append("<p>Below are example schools with space for combined ranking data (US News, Niche, QS). In a production app you'd fetch and display the live rankings from trusted APIs.</p>");
        sb.append("<div class='card'><strong>Example: Boston University</strong><p>Short intro: medium-large private research university in Boston. Strengths: business, computer science, health sciences.</p></div>");
        sb.append("<div class='card'><strong>Example: UNC Chapel Hill</strong><p>Public research university in North Carolina. Strengths: public policy, business, economics.</p></div>");
        sb.append("<p>Feature ideas: search, filter by major, combine ranking sources, acceptance rate, average GPA, tuition, net cost, scholarships.</p>");
        sb.append(footer());
        send(exch,200,sb.toString());
    }

    static void handleGpa(HttpExchange exch) throws IOException {
        String method = exch.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            StringBuilder sb = new StringBuilder();
            sb.append(header("GPA Predictor"));
            sb.append("<h1>GPA Predictor</h1>");
            sb.append("<p>Enter current grades and planned courses — this simple demo computes weighted GPA using common 4.0 scale (A=4,B=3,...). For AP/Honors it adds +1.0 to the grade value (capped at 5.0) as an example.</p>");
            sb.append("<form method='POST' action='/gpa'>"
                + "<label>Number of courses<input name='n' value='3'></label>"
                + "<p>After submit you'll see fields for each course (grade, credit type).</p>"
                + "<input type='submit' value='Continue'></form>");
            sb.append(footer());
            send(exch,200,sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String,String> data = parseForm(exch.getRequestBody(), "UTF-8");
            if (data.containsKey("n") && data.size()==1) {
                int n = 3;
                try { n = Integer.parseInt(data.get("n")); } catch (Exception e) {}
                StringBuilder sb = new StringBuilder();
                sb.append(header("GPA Predictor - Enter Grades"));
                sb.append("<h1>Provide Grades</h1>");
                sb.append("<form method='POST' action='/gpa'>");
                sb.append("<input type='hidden' name='phase' value='calc'>");
                sb.append("<input type='hidden' name='count' value='"+n+"'>");
                for (int i=1;i<=n;i++) {
                    sb.append("<div class='card'><h4>Course " + i + "</h4>"
                        + "<label>Course name<input name='course"+i+"'></label>"
                        + "<label>Grade (A/B/C/D/F)<input name='grade"+i+"'></label>"
                        + "<label>Type<select name='type"+i+"'><option>Regular</option><option>Honors</option><option>AP</option></select></label>"
                        + "</div>");
                }
                sb.append("<input type='submit' value='Calculate GPA'></form>");
                sb.append(footer());
                send(exch,200,sb.toString());
            } else if ("calc".equalsIgnoreCase(data.getOrDefault("phase",""))) {
                int n = Integer.parseInt(data.getOrDefault("count","0"));
                double totalPoints = 0.0;
                int totalCourses = 0;
                StringBuilder summary = new StringBuilder();
                summary.append(header("GPA Result"));
                summary.append("<h1>GPA Calculation</h1><div class='card'><ul>");
                for (int i=1;i<=n;i++) {
                    String grade = data.getOrDefault("grade"+i,"F").trim().toUpperCase();
                    String type = data.getOrDefault("type"+i,"Regular");
                    double base = gradeToPoints(grade);
                    double bonus = 0.0;
                    if ("Honors".equalsIgnoreCase(type)) bonus = 0.5;
                    if ("AP".equalsIgnoreCase(type)) bonus = 1.0;
                    double points = Math.min(base + bonus, 5.0); // cap at 5.0
                    summary.append("<li>Course: "+escapeHtml(data.getOrDefault("course"+i,""))+" — Grade: "+escapeHtml(grade)+", Type: "+escapeHtml(type)+", Points: "+String.format("%.2f", points)+"</li>");
                    totalPoints += points;
                    totalCourses++;
                }
                double gpa = totalCourses>0 ? totalPoints / totalCourses : 0.0;
                summary.append("</ul></div>");
                summary.append("<h3>Predicted GPA: " + String.format("%.3f", gpa) + "</h3>");
                summary.append("<p>Note: This is a simple predictor. Real GPAs depend on school scale and weight rules.</p>");
                summary.append(footer());
                send(exch,200,summary.toString());
            } else {
                exch.sendResponseHeaders(400,-1);
                exch.close();
            }
        } else {
            exch.sendResponseHeaders(405,-1);
            exch.close();
        }
    }

    static double gradeToPoints(String grade) {
        switch (grade) {
            case "A+": case "A": return 4.0;
            case "A-": return 3.7;
            case "B+": return 3.3;
            case "B": return 3.0;
            case "B-": return 2.7;
            case "C+": return 2.3;
            case "C": return 2.0;
            case "C-": return 1.7;
            case "D": return 1.0;
            case "F": default: return 0.0;
        }
    }

    static void handleInternships(HttpExchange exch) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(header("Internships"));
        sb.append("<h1>Internship Opportunities</h1><p>Example listings — in production you would let organizations submit roles and show application links.</p>");
        sb.append("<ul>");
        for (String s : internships) sb.append("<li>"+escapeHtml(s)+"</li>");
        sb.append("</ul>");
        sb.append("<p>Feature idea: allow filtering by remote/on-site, credits, duration.</p>");
        sb.append(footer());
        send(exch,200,sb.toString());
    }

    static void handleVolunteer(HttpExchange exch) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(header("Volunteering"));
        sb.append("<h1>Volunteer Opportunities</h1>");
        sb.append("<ul>");
        for (String s : volunteering) sb.append("<li>"+escapeHtml(s)+"</li>");
        sb.append("</ul>");
        sb.append("<p>Feature idea: hours tracking, certificates, nearby events based on location.</p>");
        sb.append(footer());
        send(exch,200,sb.toString());
    }

    static void handleTutoring(HttpExchange exch) throws IOException {
        String method = exch.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            StringBuilder sb = new StringBuilder();
            sb.append(header("Peer Tutoring"));
            sb.append("<h1>Peer Tutoring (1:1)</h1>");
            sb.append("<p>Sign up to be a tutor or find a tutor.</p>");
            sb.append("<div class='card'><h3>Find a tutor</h3>"
                + "<p>Search by subject (demo)</p>"
                + "<form method='GET' action='/tutoring/search'><label>Subject<input name='q'></label><input type='submit' value='Search'></form></div>");
            sb.append("<div class='card'><h3>Offer tutoring</h3>"
                + "<form method='POST' action='/tutoring'><label>Name<input name='name'></label><label>Subject<input name='subject'></label><label>Hourly rate (optional)<input name='rate'></label><input type='submit' value='Offer'></form></div>");
            sb.append("<p>Note: This demo does not implement payment or scheduling — integrate real scheduling APIs in production.</p>");
            sb.append(footer());
            send(exch,200,sb.toString());
        } else if ("POST".equalsIgnoreCase(method)) {
            Map<String,String> data = parseForm(exch.getRequestBody(), "UTF-8");
            // For demo just acknowledge
            String name = data.getOrDefault("name","Unknown");
            String subject = data.getOrDefault("subject","General");
            String rate = data.getOrDefault("rate","");
            StringBuilder sb = new StringBuilder();
            sb.append(header("Tutor Offer Received"));
            sb.append("<h1>Thanks, " + escapeHtml(name) + "!</h1>");
            sb.append("<p>You've offered tutoring in: "+escapeHtml(subject)+"</p>");
            if (!rate.isEmpty()) sb.append("<p>Suggested rate: "+escapeHtml(rate)+"</p>");
            sb.append("<p>Next step: add scheduling functionality (Google Calendar / Calendly) and a messaging system.</p>");
            sb.append(footer());
            send(exch,200,sb.toString());
        } else {
            exch.sendResponseHeaders(405,-1);
            exch.close();
        }
    }
}