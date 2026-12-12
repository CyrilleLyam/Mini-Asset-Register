package com.seanglay.miniassetregister.service.impl;

import com.seanglay.miniassetregister.dto.response.DashboardResponse;
import com.seanglay.miniassetregister.dto.response.ReportRow;
import com.seanglay.miniassetregister.export.ExcelWriter;
import com.seanglay.miniassetregister.export.Sheet;
import com.seanglay.miniassetregister.model.AssetStatus;
import com.seanglay.miniassetregister.repository.ReportRepository;
import com.seanglay.miniassetregister.service.ReportService;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final List<AssetStatus> DISPOSED = Arrays.stream(AssetStatus.values())
            .filter(AssetStatus::isDisposed)
            .toList();
    private static final List<String> HEADERS = List.of("Name", "Khmer name", "Currency", "Assets", "Total value");

    private final ReportRepository reports;
    private final ExcelWriter excel;

    @Override
    public DashboardResponse dashboard(UUID scope) {
        return new DashboardResponse(reports.totalsByInstitution(scope, DISPOSED),
                reports.totalsByCategory(scope, DISPOSED));
    }

    @Override
    public byte[] exportDashboard(UUID scope) {
        DashboardResponse dashboard = dashboard(scope);
        return excel.write(List.of(
                sheet("By institution", dashboard.getByInstitution()),
                sheet("By category", dashboard.getByCategory())));
    }

    private static Sheet sheet(String name, List<ReportRow> rows) {
        return new Sheet(name, HEADERS, rows.stream()
                .map(row -> Arrays.<Object>asList(row.getName(), row.getNameKh(), row.getCurrency(),
                        row.getAssetCount(), row.getTotalValue()))
                .toList());
    }
}
