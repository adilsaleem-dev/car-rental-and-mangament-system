package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branch_staff")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class BranchStaff extends User {

    @Column(nullable = false, length = 30)
    private String employeeID;

    /**
     * Aggregation: deleting a Branch does not delete BranchStaff.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;
}
