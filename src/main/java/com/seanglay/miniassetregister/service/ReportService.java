package com.seanglay.miniassetregister.service;

import com.seanglay.miniassetregister.dto.response.DashboardResponse;
import java.util.UUID;

public interface ReportService {

    DashboardResponse dashboard(UUID scope);

    byte[] exportDashboard(UUID scope);
}
