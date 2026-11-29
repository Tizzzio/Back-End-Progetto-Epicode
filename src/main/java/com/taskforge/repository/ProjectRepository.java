package com.taskforge.repository;
import com.taskforge.domain.Project;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.*;
public interface ProjectRepository extends JpaRepository<Project,Long> {
    @Query("select p from Project p where (:q is null or lower(p.name) like lower(concat('%',:q,'%'))) and (:before is null or p.deadline <= :before) order by p.deadline asc")
    List<Project> search(@Param("q") String query, @Param("before") LocalDate before);

    @Query("""
        select distinct p from Project p left join p.members member
        where (:admin = true
            or lower(p.owner.email) = lower(:email)
            or lower(member.email) = lower(:email)
            or exists (select t.id from Task t where t.project = p and lower(t.assignee.email) = lower(:email)))
          and (:q is null or lower(p.name) like lower(concat('%',:q,'%')))
          and (:before is null or p.deadline <= :before)
        order by p.deadline asc
        """)
    List<Project> searchVisible(@Param("q") String query, @Param("before") LocalDate before,
                               @Param("email") String email, @Param("admin") boolean admin);

    boolean existsByIdAndOwnerEmailIgnoreCase(Long id, String email);
    boolean existsByIdAndMembersEmailIgnoreCase(Long id, String email);
    boolean existsByIdAndTasksAssigneeEmailIgnoreCase(Long id, String email);
}
