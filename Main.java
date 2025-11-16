/*
 * IntelliLearn - Single-file Pure Java Learning Recommendation System
 * One file only. No external libraries. Java 8+ compatible.
 *
 * Features (single-file):
 * - Menu-driven console application
 * - Admin: add courses & modules & assessments (persisted to CSV files)
 * - Student: register, take assessments (enter marks), view progress
 * - Simple recommendation engine based on average score
 * - File-based persistence using CSV files in working directory:
 *     students.csv, courses.csv, modules.csv, assessments.csv, scores.csv
 *
 * Compile: javac IntelliLearn.java
 * Run:     java IntelliLearn
 *
 * NOTE: This is intentionally simple and framework-free to demonstrate core Java skills.
 */

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class IntelliLearn {

    /* ----------------------------
       Data model classes (static)
       ---------------------------- */

    // Student model
    static class Student {
        String id;        // generated UUID
        String name;
        String email;

        Student(String id, String name, String email) {
            this.id = id; this.name = name; this.email = email;
        }

        String toCsv() { return String.join(",", escape(id), escape(name), escape(email)); }
        static Student fromCsv(String line){
            String[] p = splitCsv(line,3);
            return new Student(p[0], p[1], p[2]);
        }
    }

    // Course model
    static class Course {
        String id; // CID#
        String name;
        String difficulty;

        Course(String id, String name, String difficulty) {
            this.id = id; this.name = name; this.difficulty = difficulty;
        }

        String toCsv(){ return String.join(",", escape(id), escape(name), escape(difficulty)); }
        static Course fromCsv(String line){
            String[] p = splitCsv(line,3);
            return new Course(p[0], p[1], p[2]);
        }
    }

    // Module model (belongs to course)
    static class Module {
        String id; // MID#
        String courseId;
        String name;
        int order;

        Module(String id, String courseId, String name, int order){
            this.id = id; this.courseId = courseId; this.name = name; this.order = order;
        }

        String toCsv(){ return String.join(",", escape(id), escape(courseId), escape(name), Integer.toString(order)); }
        static Module fromCsv(String line){
            String[] p = splitCsv(line,4);
            return new Module(p[0], p[1], p[2], Integer.parseInt(p[3]));
        }
    }

    // Assessment model (belongs to module)
    static class Assessment {
        String id; // AID#
        String moduleId;
        int totalMarks;
        int passMarks;

        Assessment(String id, String moduleId, int totalMarks, int passMarks){
            this.id = id; this.moduleId = moduleId; this.totalMarks = totalMarks; this.passMarks = passMarks;
        }

        String toCsv(){ return String.join(",", escape(id), escape(moduleId), Integer.toString(totalMarks), Integer.toString(passMarks)); }
        static Assessment fromCsv(String line){
            String[] p = splitCsv(line,4);
            return new Assessment(p[0], p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        }
    }

    // Score record (student's attempt)
    static class Score {
        String id; // SID#
        String studentId;
        String assessmentId;
        int marks;
        String date; // ISO-ish

        Score(String id, String studentId, String assessmentId, int marks, String date){
            this.id = id; this.studentId = studentId; this.assessmentId = assessmentId; this.marks = marks; this.date = date;
        }

        String toCsv(){ return String.join(",", escape(id), escape(studentId), escape(assessmentId), Integer.toString(marks), escape(date)); }
        static Score fromCsv(String line){
            String[] p = splitCsv(line,5);
            return new Score(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4]);
        }
    }

    /* ----------------------------
       File manager for persistence
       ---------------------------- */

    static class FileManager {
        // file names
        static final String STUDENT_FILE = "students.csv";
        static final String COURSE_FILE  = "courses.csv";
        static final String MODULE_FILE  = "modules.csv";
        static final String ASSESS_FILE  = "assessments.csv";
        static final String SCORES_FILE  = "scores.csv";

        static void ensureSeedData() {
            // If files missing, seed small demo dataset
            try {
                if (!new File(COURSE_FILE).exists()){
                    List<Course> cs = Arrays.asList(
                        new Course(id("C"), "Java Programming", "Beginner"),
                        new Course(id("C"), "SQL Mastery", "Intermediate"),
                        new Course(id("C"), "Cloud Essentials", "Beginner")
                    );
                    writeAll(COURSE_FILE, cs.stream().map(Course::toCsv).collect(Collectors.toList()));
                }
                if (!new File(MODULE_FILE).exists()){
                    List<Module> ms = Arrays.asList(
                        new Module(id("M"), "C1", "Java Basics", 1),
                        new Module(id("M"), "C1", "OOP Concepts", 2),
                        new Module(id("M"), "C2", "SQL Joins", 1),
                        new Module(id("M"), "C2", "Stored Procedures", 2),
                        new Module(id("M"), "C3", "Cloud Basics", 1)
                    );
                    writeAll(MODULE_FILE, ms.stream().map(Module::toCsv).collect(Collectors.toList()));
                }
                if (!new File(ASSESS_FILE).exists()){
                    List<Assessment> as = Arrays.asList(
                        new Assessment(id("A"), "M1", 50, 25),
                        new Assessment(id("A"), "M2", 50, 30),
                        new Assessment(id("A"), "M3", 40, 20),
                        new Assessment(id("A"), "M4", 40, 25),
                        new Assessment(id("A"), "M5", 30, 15)
                    );
                    writeAll(ASSESS_FILE, as.stream().map(Assessment::toCsv).collect(Collectors.toList()));
                }
                if (!new File(STUDENT_FILE).exists()){
                    writeAll(STUDENT_FILE, new ArrayList<String>());
                }
                if (!new File(SCORES_FILE).exists()){
                    writeAll(SCORES_FILE, new ArrayList<String>());
                }
            } catch (IOException e) {
                System.out.println("Error seeding data: " + e.getMessage());
            }
        }

        /* Generic readers/writers */
        static List<String> readAll(String filename) throws IOException {
            File f = new File(filename);
            if (!f.exists()) return new ArrayList<>();
            List<String> lines = new ArrayList<>();
            try(BufferedReader br = new BufferedReader(new FileReader(f))){
                String l;
                while((l = br.readLine())!=null) if(!l.trim().isEmpty()) lines.add(l);
            }
            return lines;
        }

        static void writeAll(String filename, List<String> lines) throws IOException {
            try(BufferedWriter bw = new BufferedWriter(new FileWriter(filename,false))){
                for(String l: lines) bw.write(l+"\n");
            }
        }

        static void append(String filename, String line) throws IOException {
            try(BufferedWriter bw = new BufferedWriter(new FileWriter(filename,true))){
                bw.write(line+"\n");
            }
        }

        /* Convenience: load models */
        static List<Student> loadStudents() {
            try{
                return readAll(STUDENT_FILE).stream().map(Student::fromCsv).collect(Collectors.toList());
            } catch(IOException e){ return new ArrayList<>(); }
        }
        static List<Course> loadCourses() {
            try{
                return readAll(COURSE_FILE).stream().map(Course::fromCsv).collect(Collectors.toList());
            } catch(IOException e){ return new ArrayList<>(); }
        }
        static List<Module> loadModules() {
            try{
                return readAll(MODULE_FILE).stream().map(Module::fromCsv).collect(Collectors.toList());
            } catch(IOException e){ return new ArrayList<>(); }
        }
        static List<Assessment> loadAssessments() {
            try{
                return readAll(ASSESS_FILE).stream().map(Assessment::fromCsv).collect(Collectors.toList());
            } catch(IOException e){ return new ArrayList<>(); }
        }
        static List<Score> loadScores() {
            try{
                return readAll(SCORES_FILE).stream().map(Score::fromCsv).collect(Collectors.toList());
            } catch(IOException e){ return new ArrayList<>(); }
        }
    }

    /* ----------------------------
       Engines / Business logic
       ---------------------------- */

    static class AssessmentEngine {
        // For simplicity, assessments are "enter marks manually" (could be MCQs later)
        static void takeAssessment(Scanner sc, Student student) {
            List<Assessment> assessments = FileManager.loadAssessments();
            List<Module> modules = FileManager.loadModules();
            Map<String, Module> moduleById = modules.stream().collect(Collectors.toMap(m->m.id, m->m));
            List<Assessment> sorted = new ArrayList<>(assessments);
            // show assessments grouped by course->module
            System.out.println("\nAvailable assessments:");
            for (int i=0;i<sorted.size();i++){
                Assessment a = sorted.get(i);
                Module m = moduleById.get(a.moduleId);
                System.out.printf("%d) Assessment %s - Module: %s (Total: %d, Pass: %d)%n",
                        i+1, a.id, (m!=null?m.name:"unknown"), a.totalMarks, a.passMarks);
            }
            System.out.print("Choose assessment number to take (0 to cancel): ");
            int choice = readInt(sc);
            if (choice<=0 || choice>sorted.size()){ System.out.println("Cancelled."); return; }
            Assessment a = sorted.get(choice-1);
            System.out.printf("Taking assessment %s (Total marks: %d). Enter marks obtained (0-%d): ",
                    a.id, a.totalMarks, a.totalMarks);
            int marks = readIntInRange(sc, 0, a.totalMarks);
            // record score
            String sid = id("S");
            String date = new Date().toString();
            Score s = new Score(sid, student.id, a.id, marks, date);
            try { FileManager.append(FileManager.SCORES_FILE, s.toCsv()); }
            catch(IOException e){ System.out.println("Failed to save score: "+e.getMessage()); return; }
            System.out.printf("Saved. You %s this assessment.%n", marks>=a.passMarks ? "passed":"failed");
            // Optional: auto-recommend after each assessment
            RecommendationEngine.recommendForStudent(student);
        }
    }

    static class RecommendationEngine {
        // Simple rule-based engine: avg thresholds -> recommend skill
        static void recommendForStudent(Student student){
            List<Score> scores = FileManager.loadScores().stream().filter(s->s.studentId.equals(student.id)).collect(Collectors.toList());
            if (scores.isEmpty()){
                System.out.println("No assessments yet. Take assessments to get recommendations.");
                return;
            }
            double avg = scores.stream().mapToInt(s->s.marks).average().orElse(0);
            String rec;
            String reason;
            if (avg >= 40) {
                rec = "Advanced SQL & System Design";
                reason = String.format("High average score (%.1f). Ready for advanced backend topics.", avg);
            } else if (avg >= 30) {
                rec = "Java Backend Development";
                reason = String.format("Good fundamentals (avg %.1f). Strengthen OOP and data structures.", avg);
            } else if (avg >= 20) {
                rec = "Foundations: Problem Solving & Algorithms";
                reason = String.format("Average (%.1f). Focus on core problem-solving skills.", avg);
            } else {
                rec = "Basics: Programming Fundamentals";
                reason = String.format("Low average (%.1f). Begin with basics and practice.", avg);
            }
            System.out.println("\n=== Recommendation ===");
            System.out.println("Recommended Track: " + rec);
            System.out.println("Reason: " + reason);
            System.out.println("======================\n");
            // Append to a very simple log file "recommendations.csv"
            try {
                String line = String.join(",", escape(student.id), escape(student.name), escape(rec), escape(reason), escape(new Date().toString()));
                FileManager.append("recommendations.csv", line);
            } catch(Exception ignored){}
        }
    }

    /* ----------------------------
       Utility / Menu / Main
       ---------------------------- */

    static class Menu {
        Scanner sc;
        Menu(Scanner sc){ this.sc = sc; }

        void mainLoop(){
            System.out.println("Welcome to IntelliLearn (Pure Java) - Single file demo");
            FileManager.ensureSeedData();
            while(true){
                System.out.println("\nMain Menu:");
                System.out.println("1) Student Login / Register");
                System.out.println("2) Admin Console");
                System.out.println("3) View Analytics (Top performers / Popular courses)");
                System.out.println("0) Exit");
                System.out.print("Choose: ");
                int c = readInt(sc);
                switch(c){
                    case 1: studentFlow(); break;
                    case 2: adminConsole(); break;
                    case 3: analytics(); break;
                    case 0: System.out.println("Goodbye!"); return;
                    default: System.out.println("Invalid choice."); break;
                }
            }
        }

        void studentFlow(){
            System.out.println("\nStudent Flow:");
            System.out.println("1) Register");
            System.out.println("2) Login");
            System.out.println("0) Back");
            System.out.print("Choose: ");
            int c = readInt(sc);
            if (c==1) registerStudent();
            else if (c==2) loginStudent();
            else return;
        }

        void registerStudent(){
            System.out.print("Full name: "); String name = sc.nextLine().trim();
            System.out.print("Email: "); String email = sc.nextLine().trim();
            String sid = id("U");
            Student s = new Student(sid, name, email);
            try { FileManager.append(FileManager.STUDENT_FILE, s.toCsv()); System.out.println("Registered with ID: " + s.id); }
            catch(IOException e){ System.out.println("Failed to register: "+e.getMessage()); }
        }

        void loginStudent(){
            List<Student> st = FileManager.loadStudents();
            if (st.isEmpty()){ System.out.println("No students registered yet."); return; }
            System.out.print("Enter your email to login: "); String email = sc.nextLine().trim();
            Optional<Student> os = st.stream().filter(x->x.email.equalsIgnoreCase(email)).findFirst();
            if (!os.isPresent()){ System.out.println("Student not found. Please register."); return; }
            Student s = os.get();
            System.out.println("Welcome, "+s.name+"!");
            studentMenu(s);
        }

        void studentMenu(Student s){
            while(true){
                System.out.println("\nStudent Menu:");
                System.out.println("1) Take Assessment");
                System.out.println("2) View Progress");
                System.out.println("3) Get Recommendation Now");
                System.out.println("0) Logout");
                System.out.print("Choose: ");
                int c = readInt(sc);
                switch(c){
                    case 1: AssessmentEngine.takeAssessment(sc, s); break;
                    case 2: viewProgress(s); break;
                    case 3: RecommendationEngine.recommendForStudent(s); break;
                    case 0: return;
                    default: System.out.println("Invalid."); break;
                }
            }
        }

        void viewProgress(Student s){
            List<Score> scores = FileManager.loadScores().stream().filter(x->x.studentId.equals(s.id)).collect(Collectors.toList());
            if (scores.isEmpty()){ System.out.println("No attempts yet."); return; }
            List<Assessment> ass = FileManager.loadAssessments();
            Map<String, Assessment> aMap = ass.stream().collect(Collectors.toMap(a->a.id, a->a));
            List<Module> modules = FileManager.loadModules();
            Map<String, Module> mMap = modules.stream().collect(Collectors.toMap(m->m.id, m->m));
            System.out.println("\nYour Attempts:");
            for(Score sc: scores){
                Assessment a = aMap.get(sc.assessmentId);
                Module m = (a!=null?mMap.get(a.moduleId):null);
                System.out.printf("Assessment %s | Module: %s | Marks: %d | Total: %s | Date: %s%n",
                        sc.assessmentId,
                        (m!=null?m.name:"unknown"),
                        sc.marks,
                        (a!=null?Integer.toString(a.totalMarks):"unknown"),
                        sc.date
                );
            }
        }

        void adminConsole(){
            System.out.print("Enter admin password (demo: admin123): ");
            String pw = sc.nextLine().trim();
            if (!"admin123".equals(pw)){ System.out.println("Unauthorized."); return; }
            while(true){
                System.out.println("\nAdmin Console:");
                System.out.println("1) Add Course");
                System.out.println("2) Add Module to Course");
                System.out.println("3) Add Assessment to Module");
                System.out.println("4) List Courses/Modules/Assessments");
                System.out.println("0) Back");
                System.out.print("Choose: ");
                int c = readInt(sc);
                switch(c){
                    case 1: addCourse(); break;
                    case 2: addModule(); break;
                    case 3: addAssessment(); break;
                    case 4: listAll(); break;
                    case 0: return;
                    default: System.out.println("Invalid."); break;
                }
            }
        }

        void addCourse(){
            System.out.print("Course name: "); String name = sc.nextLine().trim();
            System.out.print("Difficulty (Beginner/Intermediate/Advanced): "); String diff = sc.nextLine().trim();
            Course c = new Course(id("C"), name, diff);
            try{ FileManager.append(FileManager.COURSE_FILE, c.toCsv()); System.out.println("Added course "+c.id); }
            catch(IOException e){ System.out.println("Failed: "+e.getMessage()); }
        }

        void addModule(){
            List<Course> courses = FileManager.loadCourses();
            if (courses.isEmpty()){ System.out.println("No courses. Add a course first."); return; }
            System.out.println("Select course:");
            for (int i=0;i<courses.size();i++) System.out.printf("%d) %s (%s)%n", i+1, courses.get(i).name, courses.get(i).id);
            System.out.print("Choose: "); int ch = readInt(sc);
            if (ch<=0 || ch>courses.size()){ System.out.println("Cancelled."); return; }
            Course selected = courses.get(ch-1);
            System.out.print("Module name: "); String mname = sc.nextLine().trim();
            System.out.print("Module order (integer): "); int ord = readInt(sc);
            Module m = new Module(id("M"), selected.id, mname, ord);
            try{ FileManager.append(FileManager.MODULE_FILE, m.toCsv()); System.out.println("Added module "+m.id); }
            catch(IOException e){ System.out.println("Failed: "+e.getMessage()); }
        }

        void addAssessment(){
            List<Module> modules = FileManager.loadModules();
            if (modules.isEmpty()){ System.out.println("No modules. Add module first."); return; }
            System.out.println("Select module:");
            for (int i=0;i<modules.size();i++) System.out.printf("%d) %s (%s)%n", i+1, modules.get(i).name, modules.get(i).id);
            System.out.print("Choose: "); int ch = readInt(sc);
            if (ch<=0 || ch>modules.size()){ System.out.println("Cancelled."); return; }
            Module selected = modules.get(ch-1);
            System.out.print("Total marks (int): "); int total = readInt(sc);
            System.out.print("Pass marks (int): "); int pass = readIntInRange(sc, 0, total);
            Assessment a = new Assessment(id("A"), selected.id, total, pass);
            try{ FileManager.append(FileManager.ASSESS_FILE, a.toCsv()); System.out.println("Added assessment "+a.id); }
            catch(IOException e){ System.out.println("Failed: "+e.getMessage()); }
        }

        void listAll(){
            System.out.println("\nCourses:");
            FileManager.loadCourses().forEach(c -> System.out.printf("%s | %s | %s%n", c.id, c.name, c.difficulty));
            System.out.println("\nModules:");
            FileManager.loadModules().forEach(m -> System.out.printf("%s | %s | %s | order:%d%n", m.id, m.courseId, m.name, m.order));
            System.out.println("\nAssessments:");
            FileManager.loadAssessments().forEach(a -> System.out.printf("%s | module:%s | total:%d | pass:%d%n", a.id, a.moduleId, a.totalMarks, a.passMarks));
        }

        void analytics(){
            System.out.println("\nAnalytics:");
            List<Score> scores = FileManager.loadScores();
            if (scores.isEmpty()){ System.out.println("No scores yet."); return; }
            // Top performers by avg
            Map<String, Double> avgByStudent = new HashMap<>();
            Map<String, List<Score>> byStudent = scores.stream().collect(Collectors.groupingBy(s->s.studentId));
            for (Map.Entry<String, List<Score>> e : byStudent.entrySet()){
                double avg = e.getValue().stream().mapToInt(s->s.marks).average().orElse(0);
                avgByStudent.put(e.getKey(), avg);
            }
            // load students to map
            Map<String, Student> stMap = FileManager.loadStudents().stream().collect(Collectors.toMap(s->s.id, s->s));
            System.out.println("Top performers:");
            avgByStudent.entrySet().stream()
                    .sorted((a,b)->Double.compare(b.getValue(), a.getValue()))
                    .limit(5)
                    .forEach(en -> {
                        Student s = stMap.get(en.getKey());
                        System.out.printf("%s | %s | Avg: %.2f%n", (s!=null?s.name:en.getKey()), en.getKey(), en.getValue());
                    });
            // Most popular course by attempts
            List<Course> courses = FileManager.loadCourses();
            List<Module> modules = FileManager.loadModules();
            List<Assessment> assessments = FileManager.loadAssessments();
            Map<String,String> moduleToCourse = modules.stream().collect(Collectors.toMap(m->m.id, m->m.courseId));
            Map<String,Integer> courseAttempts = new HashMap<>();
            for (Score sc : scores){
                Assessment a = assessments.stream().filter(x->x.id.equals(sc.assessmentId)).findFirst().orElse(null);
                if (a==null) continue;
                String courseId = moduleToCourse.get(a.moduleId);
                courseAttempts.put(courseId, courseAttempts.getOrDefault(courseId,0)+1);
            }
            System.out.println("\nMost popular courses (by attempts):");
            courses.stream().sorted((a,b)->Integer.compare(courseAttempts.getOrDefault(b.id,0), courseAttempts.getOrDefault(a.id,0)))
                    .forEach(c -> System.out.printf("%s | %s attempts%n", c.name, courseAttempts.getOrDefault(c.id,0)));
        }
    }

    /* ----------------------------
       Helper utilities
       ---------------------------- */

    static String id(String prefix){
        // Simple deterministic-ish id: prefix + incremental counter based on time hash (keeps short)
        return prefix + Math.abs(UUID.randomUUID().toString().substring(0,6)).toUpperCase();
    }

    static int readInt(Scanner sc){
        try{
            String line = sc.nextLine().trim();
            return Integer.parseInt(line);
        } catch(Exception e){
            return -1;
        }
    }

    static int readIntInRange(Scanner sc, int lo, int hi){
        while(true){
            int v = readInt(sc);
            if (v>=lo && v<=hi) return v;
            System.out.printf("Enter integer between %d and %d: ", lo, hi);
        }
    }

    // CSV helpers (very simple escaping - wraps fields containing comma in quotes)
    static String escape(String s){
        if (s==null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"","\"\"") + "\"";
        }
        return s;
    }
    static String[] splitCsv(String line, int expected){
        // naive but works for our simple data (handles quoted fields with commas)
        List<String> out = new ArrayList<>();
        boolean inQ = false;
        StringBuilder cur = new StringBuilder();
        for (int i=0;i<line.length();i++){
            char ch = line.charAt(i);
            if (ch=='"' ){
                // handle escaped quote
                if (inQ && i+1<line.length() && line.charAt(i+1)=='"'){
                    cur.append('"'); i++; // skip doubled quote
                } else {
                    inQ = !inQ;
                }
            } else if (ch==',' && !inQ){
                out.add(cur.toString());
                cur.setLength(0);
            } else cur.append(ch);
        }
        out.add(cur.toString());
        // pad if needed
        while(out.size()<expected) out.add("");
        return out.toArray(new String[0]);
    }

    /* ----------------------------
       Main entry
       ---------------------------- */

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Menu menu = new Menu(sc);
        menu.mainLoop();
        sc.close();
    }
}
