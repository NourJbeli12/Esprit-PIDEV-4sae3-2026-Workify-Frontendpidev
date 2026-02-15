package com.workify.userservice.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdminStatisticsDto {
    private long totalUsers;
    private long activeFreelancers;
    private long projectsInProgress;
    private double monthlyRevenue;
}
