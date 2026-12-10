package com.driveeasy.crfms.common.interfaces;

import com.driveeasy.crfms.reporting.Report;

/**
 * ISP: Read-only reporting capability for Admin / Branch Managers.
 */
public interface IReportViewer {
    Report viewBranchReport(Long branchId);
}
