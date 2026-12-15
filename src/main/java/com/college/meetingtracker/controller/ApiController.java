
package com.college.meetingtracker.controller;

import com.college.meetingtracker.model.*;
import com.college.meetingtracker.repository.*;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final UserRepository users;
    private final MeetingRepository meetings;
    private final MeetingMinutesRepository minutes;
    private final ActionItemRepository actions;
    private final ParticipantRepository participants;
    private final PasswordEncoder encoder;

    public ApiController(
            UserRepository users,
            MeetingRepository meetings,
            MeetingMinutesRepository minutes,
            ActionItemRepository actions,
            ParticipantRepository participants,
            PasswordEncoder encoder) {

        this.users = users;
        this.meetings = meetings;
        this.minutes = minutes;
        this.actions = actions;
        this.participants = participants;
        this.encoder = encoder;
    }

    // ---------------- COMMON METHODS ----------------

    private User current(HttpSession session) {
        Long id = (Long) session.getAttribute("userId");

        return id == null
                ? null
                : users.findById(id).orElse(null);
    }

    private ResponseEntity<?> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Please log in first."));
    }

    private boolean canManage(User user) {
        return user != null &&
                List.of("ADMIN", "PRINCIPAL", "HOD")
                        .contains(user.getRole());
    }

    // ---------------- LOGIN ----------------

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> body,
            HttpSession session) {

        User user = users.findByEmail(
                body.getOrDefault("email", "")).orElse(null);

        if (user == null ||
                !encoder.matches(
                        body.getOrDefault("password", ""),
                        user.getPassword())) {

            return ResponseEntity.status(401)
                    .body(Map.of(
                            "message",
                            "Invalid email or password."));
        }

        session.setAttribute("userId", user.getUserId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", user.getUserId());
        result.put("name", user.getName());
        result.put("email", user.getEmail());
        result.put("role", user.getRole());
        result.put("department", user.getDepartment());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();

        return ResponseEntity.ok(
                Map.of("message", "Logged out"));
    }

    @GetMapping("/auth/me")
    public ResponseEntity<?> me(HttpSession session) {

        User user = current(session);

        if (user == null) {
            return unauthorized();
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", user.getUserId());
        result.put("name", user.getName());
        result.put("email", user.getEmail());
        result.put("role", user.getRole());
        result.put("department", user.getDepartment());

        return ResponseEntity.ok(result);
    }

    // ---------------- USERS ----------------

    @GetMapping("/users")
    public ResponseEntity<?> getUsers(HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        // Student users are excluded from the application user list.
        return ResponseEntity.ok(
                users.findAll().stream()
                        .filter(u -> !"STUDENT".equals(u.getRole()))
                        .map(u -> {
                            Map<String, Object> data = new LinkedHashMap<>();

                            data.put("userId", u.getUserId());
                            data.put("name", u.getName());
                            data.put("email", u.getEmail());
                            data.put("role", u.getRole());
                            data.put("department", u.getDepartment());

                            return data;
                        })
                        .toList());
    }

    @PostMapping("/users")
    public ResponseEntity<?> addUser(
            @RequestBody User user,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        if (!canManage(actor)) {
            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "Only Admin, Principal or HOD can add users."));
        }

        if ("STUDENT".equals(user.getRole())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Student accounts are not supported."));
        }

        if (users.findByEmail(user.getEmail()).isPresent()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Email already exists."));
        }

        user.setPassword(
                encoder.encode(user.getPassword()));

        return ResponseEntity.ok(users.save(user));
    }

    // ---------------- MEETINGS ----------------

    @GetMapping("/meetings")
    public ResponseEntity<?> getMeetings(HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        return ResponseEntity.ok(
                meetings.findAllByOrderByMeetingDateDesc());
    }

    @PostMapping("/meetings")
    public ResponseEntity<?> createMeeting(
            @RequestBody Meeting meeting,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        if (!canManage(actor)) {
            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "You do not have permission to create meetings."));
        }

        meeting.setCreatedBy(actor.getUserId());
        meeting.setCreatedByName(actor.getName());

        return ResponseEntity.ok(meetings.save(meeting));
    }

    @GetMapping("/meetings/{id}")
    public ResponseEntity<?> getMeeting(
            @PathVariable Long id,
            HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        return meetings.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // ---------------- MINUTES ----------------

    @PostMapping("/minutes")
    public ResponseEntity<?> saveMinutes(
            @RequestBody MeetingMinutes meetingMinutes,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        if (!canManage(actor)) {
            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "Only Admin, Principal or HOD can record minutes."));
        }

        meetingMinutes.setRecordedBy(actor.getUserId());
        meetingMinutes.setRecordedByName(actor.getName());

        MeetingMinutes existing = minutes.findByMeetingId(
                meetingMinutes.getMeetingId()).orElse(null);

        if (existing != null) {
            meetingMinutes.setMinutesId(
                    existing.getMinutesId());
        }

        return ResponseEntity.ok(
                minutes.save(meetingMinutes));
    }

    @GetMapping("/minutes/{meetingId}")
    public ResponseEntity<?> getMinutes(
            @PathVariable Long meetingId,
            HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        return ResponseEntity.ok(
                minutes.findByMeetingId(meetingId)
                        .orElse(new MeetingMinutes()));
    }

    // ---------------- ACTION TRACKING ----------------

    @GetMapping("/actions")
    public ResponseEntity<?> getActions(HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        List<ActionItem> result;

        if ("ADMIN".equals(actor.getRole())) {

            result = actions.findAll();

        } else {

            result = actions.findAll().stream()
                    .filter(a -> Objects.equals(
                            a.getAssignedTo(),
                            actor.getUserId())
                            ||
                            Objects.equals(
                                    a.getAssignedBy(),
                                    actor.getUserId())
                            ||
                            Objects.equals(
                                    a.getVerifierRole(),
                                    actor.getRole()))
                    .toList();
        }

        return ResponseEntity.ok(result);
    }

    // ---------------- ASSIGN TASK ----------------

    @PostMapping("/actions")
    public ResponseEntity<?> createAction(
            @RequestBody ActionItem action,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        if (action.getMeetingId() == null ||
                action.getAssignedTo() == null ||
                action.getTaskDescription() == null ||
                action.getTaskDescription().isBlank() ||
                action.getDeadline() == null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Meeting, task description, assignee and deadline are required."));
        }

        Meeting meeting = meetings.findById(
                action.getMeetingId()).orElse(null);

        if (meeting == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Meeting not found."));
        }

        User assigned = users.findById(
                action.getAssignedTo()).orElse(null);

        if (assigned == null ||
                "STUDENT".equals(assigned.getRole())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Invalid assigned user."));
        }

        String meetingType = meeting.getMeetingType();
        String actorRole = actor.getRole();
        String assignedRole = assigned.getRole();

        String verifierRole;

        if ("PRINCIPAL_HOD_SECURITY".equals(meetingType)) {

            if (!"SECURITY".equals(actorRole) ||
                    !List.of("HOD", "FACULTY")
                            .contains(assignedRole)) {

                return ResponseEntity.status(403)
                        .body(Map.of(
                                "message",
                                "Security can assign tasks only to HOD or Faculty in this meeting."));
            }

            verifierRole = "PRINCIPAL";

        } else if ("HOD_FACULTY".equals(meetingType)) {

            if (!"HOD".equals(actorRole) ||
                    !"FACULTY".equals(assignedRole)) {

                return ResponseEntity.status(403)
                        .body(Map.of(
                                "message",
                                "HOD can assign tasks only to Faculty in this meeting."));
            }

            verifierRole = "HOD";

        } else if ("PRINCIPAL_HOD".equals(meetingType)) {

            if (!"PRINCIPAL".equals(actorRole) ||
                    !"HOD".equals(assignedRole)) {

                return ResponseEntity.status(403)
                        .body(Map.of(
                                "message",
                                "Principal can assign tasks only to HOD in this meeting."));
            }

            verifierRole = "PRINCIPAL";

        } else {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Invalid meeting type."));
        }

        action.setAssignedToName(assigned.getName());

        action.setAssignedBy(actor.getUserId());
        action.setAssignedByName(actor.getName());

        action.setVerifierRole(verifierRole);

        action.setStatus("PENDING");
        action.setVerificationStatus("NOT_SUBMITTED");

        action.setVerifiedBy(null);
        action.setVerificationRemarks(null);
        action.setCompletedAt(null);

        return ResponseEntity.ok(actions.save(action));
    }

    // ---------------- SUBMIT COMPLETED WORK ----------------

    @PostMapping("/actions/{id}/submit")
    public ResponseEntity<?> submitAction(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        ActionItem action = actions.findById(id).orElse(null);

        if (action == null) {
            return ResponseEntity.notFound().build();
        }

        if (!Objects.equals(
                action.getAssignedTo(),
                actor.getUserId())) {

            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "You can submit only your assigned tasks."));
        }

        if ("SUBMITTED".equals(action.getVerificationStatus()) ||
                "VERIFIED".equals(action.getVerificationStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "This task cannot be submitted again right now."));
        }

        String remarks = body.getOrDefault(
                "actionRemarks", "").trim();

        if (remarks.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Enter completion remarks before submitting."));
        }

        action.setActionRemarks(remarks);
        action.setStatus("IN_PROGRESS");
        action.setVerificationStatus("SUBMITTED");

        action.setVerifiedBy(null);
        action.setVerificationRemarks(null);
        action.setCompletedAt(null);

        return ResponseEntity.ok(actions.save(action));
    }

    // ---------------- APPROVE OR REJECT TASK ----------------

    @PostMapping("/actions/{id}/verify")
    public ResponseEntity<?> verifyAction(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        ActionItem action = actions.findById(id).orElse(null);

        if (action == null) {
            return ResponseEntity.notFound().build();
        }

        if (!Objects.equals(
                action.getVerifierRole(),
                actor.getRole())) {

            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "You are not authorized to verify this task."));
        }

        if (!"SUBMITTED".equals(
                action.getVerificationStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "This task is not waiting for verification."));
        }

        String decision = body.getOrDefault(
                "decision", "").trim().toUpperCase();

        String remarks = body.getOrDefault(
                "remarks", "").trim();

        if ("APPROVE".equals(decision)) {

            action.setVerificationStatus("VERIFIED");
            action.setStatus("COMPLETED");
            action.setCompletedAt(LocalDate.now());
            action.setVerifiedBy(actor.getUserId());
            action.setVerificationRemarks(remarks);

        } else if ("REJECT".equals(decision)) {

            if (remarks.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Please provide a rejection reason."));
            }

            action.setVerificationStatus("REJECTED");
            action.setStatus("IN_PROGRESS");
            action.setCompletedAt(null);
            action.setVerifiedBy(actor.getUserId());
            action.setVerificationRemarks(remarks);

        } else {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Decision must be APPROVE or REJECT."));
        }

        return ResponseEntity.ok(actions.save(action));
    }

    // ---------------- UPDATE TASK REMARKS / STATUS ----------------

    @PutMapping("/actions/{id}")
    public ResponseEntity<?> updateAction(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        ActionItem action = actions.findById(id).orElse(null);

        if (action == null) {
            return ResponseEntity.notFound().build();
        }

        boolean admin = "ADMIN".equals(actor.getRole());

        boolean assigned = Objects.equals(
                action.getAssignedTo(),
                actor.getUserId());

        if (!admin && !assigned) {
            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "You cannot update this task."));
        }

        if ("SUBMITTED".equals(action.getVerificationStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "This task is awaiting verification and cannot be edited."));
        }

        if (body.containsKey("status")) {

            String status = body.get("status")
                    .trim()
                    .toUpperCase();

            if (!List.of("PENDING", "IN_PROGRESS")
                    .contains(status)) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "message",
                                "Only the designated verifier can complete a task."));
            }

            action.setStatus(status);
            action.setCompletedAt(null);
        }

        if (body.containsKey("actionRemarks")) {
            action.setActionRemarks(
                    body.get("actionRemarks"));
        }

        return ResponseEntity.ok(actions.save(action));
    }

    // ---------------- PARTICIPANTS ----------------

    @GetMapping("/participants/{meetingId}")
    public ResponseEntity<?> getParticipants(
            @PathVariable Long meetingId,
            HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        return ResponseEntity.ok(
                participants.findByMeetingId(meetingId));
    }

    @PostMapping("/participants/{meetingId}")
    public ResponseEntity<?> saveParticipants(
            @PathVariable Long meetingId,
            @RequestBody List<Long> userIds,
            HttpSession session) {

        User actor = current(session);

        if (actor == null) {
            return unauthorized();
        }

        if (!canManage(actor)) {
            return ResponseEntity.status(403)
                    .body(Map.of(
                            "message",
                            "Only Admin, Principal or HOD can manage participants."));
        }

        if (!meetings.existsById(meetingId)) {
            return ResponseEntity.notFound().build();
        }

        participants.deleteAll(
                participants.findByMeetingId(meetingId));

        List<Participant> saved = new ArrayList<>();

        for (Long userId : userIds) {

            User person = users.findById(userId).orElse(null);

            if (person != null &&
                    !"STUDENT".equals(person.getRole())) {

                Participant participant = new Participant();

                participant.setMeetingId(meetingId);
                participant.setUserId(userId);
                participant.setUserName(person.getName());
                participant.setAttendanceStatus("PRESENT");

                saved.add(participants.save(participant));
            }
        }

        return ResponseEntity.ok(saved);
    }

    // ---------------- ATR REPORT ----------------

    @GetMapping("/reports/{meetingId}")
    public ResponseEntity<?> report(
            @PathVariable Long meetingId,
            HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        Meeting meeting = meetings.findById(meetingId)
                .orElse(null);

        if (meeting == null) {
            return ResponseEntity.notFound().build();
        }

        List<ActionItem> list = actions.findByMeetingId(meetingId);

        long completed = list.stream()
                .filter(a -> "COMPLETED".equals(a.getStatus()))
                .count();

        long inProgress = list.stream()
                .filter(a -> "IN_PROGRESS".equals(a.getStatus()))
                .count();

        long pending = list.stream()
                .filter(a -> !"COMPLETED".equals(a.getStatus()) &&
                        !"IN_PROGRESS".equals(a.getStatus()))
                .count();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("meeting", meeting);
        result.put(
                "minutes",
                minutes.findByMeetingId(meetingId).orElse(null));

        result.put("actions", list);
        result.put("total", list.size());
        result.put("completed", completed);
        result.put("inProgress", inProgress);
        result.put("pending", pending);

        result.put(
                "overdue",
                list.stream()
                        .filter(a -> a.getDeadline() != null &&
                                a.getDeadline().isBefore(LocalDate.now()) &&
                                !"COMPLETED".equals(a.getStatus()))
                        .count());

        return ResponseEntity.ok(result);
    }

    // ---------------- DASHBOARD ----------------

    @GetMapping("/dashboard")
    public ResponseEntity<?> dashboard(HttpSession session) {

        if (current(session) == null) {
            return unauthorized();
        }

        List<ActionItem> all = actions.findAll();

        LocalDate today = LocalDate.now();

        return ResponseEntity.ok(
                Map.of(
                        "meetings", meetings.count(),
                        "actions", all.size(),

                        "completed",
                        all.stream()
                                .filter(a -> "COMPLETED".equals(a.getStatus()))
                                .count(),

                        "inProgress",
                        all.stream()
                                .filter(a -> "IN_PROGRESS".equals(a.getStatus()))
                                .count(),

                        "pending",
                        all.stream()
                                .filter(a -> !"COMPLETED".equals(a.getStatus()) &&
                                        !"IN_PROGRESS".equals(a.getStatus()) &&
                                        (a.getDeadline() == null ||
                                                !a.getDeadline().isBefore(today)))
                                .count(),

                        "overdue",
                        all.stream()
                                .filter(a -> a.getDeadline() != null &&
                                        a.getDeadline().isBefore(today) &&
                                        !"COMPLETED".equals(a.getStatus()))
                                .count()));
    }
}
