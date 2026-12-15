package com.college.meetingtracker.model;

import jakarta.persistence.*;

@Entity
@Table(name="participants")
public class Participant {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long participantId;
    private Long meetingId;
    private Long userId;
    private String userName;
    private String attendanceStatus = "PRESENT";

    public Participant() {}
    public Long getParticipantId(){return participantId;} public void setParticipantId(Long v){participantId=v;}
    public Long getMeetingId(){return meetingId;} public void setMeetingId(Long v){meetingId=v;}
    public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
    public String getUserName(){return userName;} public void setUserName(String v){userName=v;}
    public String getAttendanceStatus(){return attendanceStatus;} public void setAttendanceStatus(String v){attendanceStatus=v;}
}
