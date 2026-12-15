package com.college.meetingtracker.model;

import jakarta.persistence.*;

@Entity
@Table(name="meeting_minutes")
public class MeetingMinutes {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long minutesId;
    private Long meetingId;
    @Column(length=5000) private String discussion;
    @Column(length=5000) private String decision;
    @Column(length=3000) private String summary;
    private Long recordedBy;
    private String recordedByName;

    public MeetingMinutes() {}
    public Long getMinutesId(){return minutesId;} public void setMinutesId(Long v){minutesId=v;}
    public Long getMeetingId(){return meetingId;} public void setMeetingId(Long v){meetingId=v;}
    public String getDiscussion(){return discussion;} public void setDiscussion(String v){discussion=v;}
    public String getDecision(){return decision;} public void setDecision(String v){decision=v;}
    public String getSummary(){return summary;} public void setSummary(String v){summary=v;}
    public Long getRecordedBy(){return recordedBy;} public void setRecordedBy(Long v){recordedBy=v;}
    public String getRecordedByName(){return recordedByName;} public void setRecordedByName(String v){recordedByName=v;}
}
