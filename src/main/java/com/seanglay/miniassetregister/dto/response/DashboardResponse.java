package com.seanglay.miniassetregister.dto.response;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {

    private List<ReportRow> byInstitution;

    private List<ReportRow> byCategory;
}
