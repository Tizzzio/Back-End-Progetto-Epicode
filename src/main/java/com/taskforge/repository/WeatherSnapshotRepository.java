package com.taskforge.repository;
import com.taskforge.domain.WeatherSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface WeatherSnapshotRepository extends JpaRepository<WeatherSnapshot,Long> { Optional<WeatherSnapshot> findTopByProjectIdOrderByFetchedAtDesc(Long projectId); }
