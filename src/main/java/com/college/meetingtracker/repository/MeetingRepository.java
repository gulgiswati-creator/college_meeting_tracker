package com.college.meetingtracker.repository;
import com.college.meetingtracker.model.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MeetingRepository extends JpaRepository<Meeting,Long> {
    List<Meeting> findAllByOrderByMeetingDateDesc();
}
