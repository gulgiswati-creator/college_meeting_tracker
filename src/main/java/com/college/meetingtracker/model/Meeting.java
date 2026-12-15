package com.college.meetingtracker.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name="meetings")
public class Meeting {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long meetingId;
    private String meetingTitle;
    private String meetingType;
    private String department;
    private LocalDate meetingDate;
    private LocalTime meetingTime;
    private String venue;
    @Column(length=3000) private String agenda;
    private Long createdBy;
    private String createdByName;

    public Meeting() {}
    public Long getMeetingId(){return meetingId;} public void setMeetingId(Long v){meetingId=v;}
    public String getMeetingTitle(){return meetingTitle;} public void setMeetingTitle(String v){meetingTitle=v;}
    public String getMeetingType(){return meetingType;} public void setMeetingType(String v){meetingType=v;}
    public String getDepartment(){return department;} public void setDepartment(String v){department=v;}
    public LocalDate getMeetingDate(){return meetingDate;} public void setMeetingDate(LocalDate v){meetingDate=v;}
    public LocalTime getMeetingTime(){return meetingTime;} public void setMeetingTime(LocalTime v){meetingTime=v;}
    public String getVenue(){return venue;} public void setVenue(String v){venue=v;}
    public String getAgenda(){return agenda;} public void setAgenda(String v){agenda=v;}
    public Long getCreatedBy(){return createdBy;} public void setCreatedBy(Long v){createdBy=v;}
    public String getCreatedByName(){return createdByName;} public void setCreatedByName(String v){createdByName=v;}
}
