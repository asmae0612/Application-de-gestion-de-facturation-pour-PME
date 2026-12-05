package com.pme.repository;

import com.pme.domain.AuditLog;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;

public class AuditLogRepository extends GenericRepository<AuditLog, Integer> {
    public AuditLogRepository(DataSource dataSource) {
        super(AuditLog.class, dataSource);
    }
}