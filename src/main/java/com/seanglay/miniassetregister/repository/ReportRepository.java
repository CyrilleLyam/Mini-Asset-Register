package com.seanglay.miniassetregister.repository;

import com.seanglay.miniassetregister.dto.response.ReportRow;
import com.seanglay.miniassetregister.model.Asset;
import com.seanglay.miniassetregister.model.AssetStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ReportRepository extends Repository<Asset, UUID> {

    @Query("""
            select new com.seanglay.miniassetregister.dto.response.ReportRow(
                i.id, i.nameEn, i.nameKh, a.currency, count(a), sum(a.value))
            from Asset a join a.institution i
            where a.status not in :excluded and (:institutionId is null or i.id = :institutionId)
            group by i.id, i.nameEn, i.nameKh, a.currency
            order by i.nameEn, a.currency""")
    List<ReportRow> totalsByInstitution(UUID institutionId, Collection<AssetStatus> excluded);

    @Query("""
            select new com.seanglay.miniassetregister.dto.response.ReportRow(
                c.id, c.name, cast(null as string), a.currency, count(a), sum(a.value))
            from Asset a join a.category c
            where a.status not in :excluded and (:institutionId is null or a.institution.id = :institutionId)
            group by c.id, c.name, a.currency
            order by c.name, a.currency""")
    List<ReportRow> totalsByCategory(UUID institutionId, Collection<AssetStatus> excluded);
}
