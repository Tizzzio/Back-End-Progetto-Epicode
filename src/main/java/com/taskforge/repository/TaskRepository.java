package com.taskforge.repository;
import com.taskforge.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface TaskRepository extends JpaRepository<Task,Long> {
    @Query("select t from Task t where (:status is null or t.status=:status) and (:priority is null or t.priority=:priority) and (:projectId is null or t.project.id=:projectId) order by t.dueDate asc nulls last")
    List<Task> filter(@Param("status") TaskStatus status,@Param("priority") Priority priority,@Param("projectId") Long projectId);

    @Query("""
        select t from Task t
        where (:status is null or t.status = :status)
          and (:priority is null or t.priority = :priority)
          and (:projectId is null or t.project.id = :projectId)
          and (:admin = true or lower(t.project.owner.email) = lower(:email)
               or exists (select m.id from Project p join p.members m where p = t.project and lower(m.email) = lower(:email))
               or lower(t.assignee.email) = lower(:email))
        order by t.dueDate asc nulls last
        """)
    List<Task> filterVisible(@Param("status") TaskStatus status, @Param("priority") Priority priority,
                             @Param("projectId") Long projectId, @Param("email") String email,
                             @Param("admin") boolean admin);

    @Query("""
        select t.status, count(t) from Task t
        where (:admin = true or lower(t.project.owner.email) = lower(:email)
               or exists (select m.id from Project p join p.members m where p = t.project and lower(m.email) = lower(:email))
               or lower(t.assignee.email) = lower(:email))
        group by t.status
        """)
    List<Object[]> countVisibleByStatus(@Param("email") String email, @Param("admin") boolean admin);

    boolean existsByIdAndAssigneeEmailIgnoreCase(Long id, String email);
    boolean existsByIdAndProjectOwnerEmailIgnoreCase(Long id, String email);
    @Query("select t.status, count(t) from Task t group by t.status")
    List<Object[]> countByStatus();
}
