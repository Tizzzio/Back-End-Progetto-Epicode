package com.taskforge.service;

import com.taskforge.domain.*;
import com.taskforge.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.*;

@Service @RequiredArgsConstructor
public class ExternalIntegrationService {
    private final ProjectRepository projects; private final WeatherSnapshotRepository weather;
    private final RestClient client=RestClient.builder().build();
    public Map<?,?> demoUser(){return client.get().uri("https://jsonplaceholder.typicode.com/users/1").retrieve().body(Map.class);}
    public WeatherSnapshot forecast(Long projectId){
        Project p=projects.findById(projectId).orElseThrow();
        if(p.getCity()==null || p.getCity().isBlank()) throw new IllegalArgumentException("Project city is required for weather forecast");
        Map<?,?> geo=client.get().uri(uriBuilder->uriBuilder.scheme("https").host("geocoding-api.open-meteo.com").path("/v1/search").queryParam("name",p.getCity()).queryParam("count",1).queryParam("language","en").queryParam("format","json").build()).retrieve().body(Map.class);
        List<?> results=(List<?>)geo.get("results"); if(results==null||results.isEmpty()) throw new IllegalArgumentException("City not found");
        Map<?,?> location=(Map<?,?>)results.get(0); double lat=((Number)location.get("latitude")).doubleValue(), lon=((Number)location.get("longitude")).doubleValue();
        Map<?,?> forecast=client.get().uri(uriBuilder->uriBuilder.scheme("https").host("api.open-meteo.com").path("/v1/forecast").queryParam("latitude",lat).queryParam("longitude",lon).queryParam("current","temperature_2m,weather_code").build()).retrieve().body(Map.class);
        Map<?,?> current=(Map<?,?>)forecast.get("current"); WeatherSnapshot snapshot=new WeatherSnapshot();snapshot.setProject(p);snapshot.setCity(p.getCity());snapshot.setTemperature(((Number)current.get("temperature_2m")).doubleValue());snapshot.setDescription("Open-Meteo weather code "+current.get("weather_code"));return weather.save(snapshot);
    }
}
