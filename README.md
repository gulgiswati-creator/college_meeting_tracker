# College Meeting Tracker with Action Taken Reports

A full-stack college meeting management prototype using Java, Spring Boot, MySQL, HTML, CSS and JavaScript.

## Technology
- Java 17
- Spring Boot 3.3.5
- Maven 3.9+
- MySQL 8
- HTML5, CSS3 and JavaScript
- Spring Data JPA / Hibernate
- BCrypt password hashing

## 1. Install prerequisites

### Java 17
Install JDK 17. Open a new terminal and verify:
```powershell
java -version
```

### Maven
This project uses Maven. If `mvn` is not recognized on Windows:
1. Download the **Binary zip archive** for Apache Maven 3.9.x from https://maven.apache.org/download.cgi
2. Extract it, for example to `C:\apache-maven-3.9.9`.
3. Open Windows Search and search **Edit the system environment variables**.
4. Click **Environment Variables**.
5. Under System variables, select `Path` > Edit > New.
6. Add `C:\apache-maven-3.9.9\bin` (use your actual extracted folder).
7. Click OK on all windows and restart VS Code.
8. Verify in a NEW VS Code terminal:
```powershell
mvn -version
```
It should show Maven and Java 17.

### MySQL
Install and start MySQL Server 8. MySQL Workbench is optional.

## 2. Create the database
Open MySQL Workbench or MySQL Command Line Client and run:
```sql
CREATE DATABASE college_meeting_tracker;
```

## 3. Configure the database password
Open:
`src/main/resources/application.properties`

Change:
`spring.datasource.password=CHANGE_ME`

Replace `CHANGE_ME` with your MySQL root password. If your MySQL username is not `root`, change `spring.datasource.username` too. Save the file.

## 4. Open in VS Code
1. Extract `College_Meeting_Tracker.zip`.
2. In VS Code choose **File > Open Folder**.
3. Select the extracted `College_Meeting_Tracker` folder (the folder containing `pom.xml`).
4. Wait for the Java extensions to finish loading.

## 5. Run the project
In VS Code choose **Terminal > New Terminal**. Confirm that the terminal is in the folder containing `pom.xml`, then run:
```powershell
mvn spring-boot:run
```
Wait until the terminal displays `Started MeetingTrackerApplication`.

## 6. Open the application
Open your browser:
http://localhost:8080

## Demo login accounts
Passwords are case-sensitive. These are classroom demonstration accounts; change them before any real deployment.

| Role | Email | Password |
|---|---|---|
| Admin | admin@college.com | Admin@123 |
| Principal | principal@college.com | Principal@123 |
| HOD | hod@college.com | Hod@123 |
| Faculty | faculty@college.com | Faculty@123 |
| Security | security@college.com | Security@123 |
| Student Representative | student@college.com | Student@123 |

The accounts are inserted automatically the first time the application starts. Passwords are stored as BCrypt hashes.

## Modules included
1. Login and role-based user management
2. Meeting management with the three college meeting categories
3. Minutes of Meeting (discussion, decisions and summary)
4. Participant selection and attendance records
5. Action item assignment with responsible person and deadline
6. Action tracking with pending, in-progress, completed and overdue states
7. Meeting-wise Action Taken Report with browser Print > Save as PDF

## Database tables
Hibernate creates/updates these five tables automatically:
- `users`
- `meetings`
- `meeting_minutes`
- `action_items`
- `participants`

## PDF export
Open ATR Reports, select a meeting, and click **Export / Save as PDF**. In the browser print dialog, select **Save as PDF**.

## Important notes
- The app creates the database if the configured MySQL user has permission; you can also create it manually as shown above.
- The participant screen saves selected users as PRESENT. More detailed attendance editing can be added as an extension.
- This is an academic prototype. Before production use, add CSRF protection, tighter per-role authorization, audit logging, backups, HTTPS and password-change functionality.
- To stop the server, press `Ctrl + C` in the VS Code terminal.
