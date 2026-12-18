package com.taskforge.repository;
import com.taskforge.domain.WeatherSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
public interface WeatherSnapshotRepository extends JpaRepository<WeatherSnapshot,Long> {}
