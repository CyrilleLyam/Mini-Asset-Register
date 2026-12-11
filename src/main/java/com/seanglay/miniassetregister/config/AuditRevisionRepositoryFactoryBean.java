package com.seanglay.miniassetregister.config;

import com.seanglay.miniassetregister.model.AuditRevision;
import org.springframework.data.envers.repository.support.EnversRevisionRepositoryFactoryBean;
import org.springframework.data.repository.history.RevisionRepository;

public class AuditRevisionRepositoryFactoryBean<T extends RevisionRepository<S, ID, N>, S, ID,
        N extends Number & Comparable<N>> extends EnversRevisionRepositoryFactoryBean<T, S, ID, N> {

    public AuditRevisionRepositoryFactoryBean(Class<? extends T> repositoryInterface) {
        super(repositoryInterface);
        setRevisionEntityClass(AuditRevision.class);
    }
}
