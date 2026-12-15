package com.college.meetingtracker.repository;
import com.college.meetingtracker.model.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ParticipantRepository extends JpaRepository<Participant,Long> {
    List<Participant> findByMeetingId(Long meetingId);
}
