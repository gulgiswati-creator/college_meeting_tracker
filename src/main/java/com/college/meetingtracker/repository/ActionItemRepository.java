package com.college.meetingtracker.repository;
import com.college.meetingtracker.model.ActionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ActionItemRepository extends JpaRepository<ActionItem,Long> {
    List<ActionItem> findByMeetingId(Long meetingId);
}
