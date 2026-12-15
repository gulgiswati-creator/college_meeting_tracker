package com.college.meetingtracker.repository;
import com.college.meetingtracker.model.MeetingMinutes;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface MeetingMinutesRepository extends JpaRepository<MeetingMinutes,Long> {
    Optional<MeetingMinutes> findByMeetingId(Long meetingId);
}
