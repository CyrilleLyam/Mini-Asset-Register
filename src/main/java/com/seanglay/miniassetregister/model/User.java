package com.seanglay.miniassetregister.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.AuditOverride;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
@Audited
@AuditOverride(forClass = BaseEntity.class)
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @NotAudited
    @Column(nullable = false)
    private String password;
}
