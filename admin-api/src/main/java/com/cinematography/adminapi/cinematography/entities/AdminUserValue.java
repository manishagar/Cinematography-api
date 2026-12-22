package com.cinematography.adminapi.cinematography.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Data
@Builder
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class AdminUserValue {
	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_id_seq")
	@SequenceGenerator(name = "user_id_seq", sequenceName = "user_id_seq", allocationSize = 1, initialValue = 1)
	@Column(name = "user_id", unique = true)
	private Long userId;
	@Column(name = "username", columnDefinition = "varchar(50)")
	private String username;
	@JsonIgnore
	@ToString.Exclude
	@Column(name = "password", columnDefinition = "varchar(255)")
	private String password;
	@Column(name = "name", columnDefinition = "varchar(20)")
	private String name;
	@Column(name = "surname", columnDefinition = "varchar(20)")
	private String surname;
	@Column(name = "gender", columnDefinition = "varchar(10)")
	private String gender;
	@Column(name = "status", columnDefinition = "varchar(10)")
	private String status;
	@Column(name = "expiry")
	private LocalDateTime expiry;
	@Column(name = "login_dt")
	private LocalDateTime loginDt;
	@Column(name = "creation_dt")
	private LocalDateTime creationDt;
	@Column(name = "updated_dt")
	private LocalDateTime updatedDt;
	@Column(name = "phone", columnDefinition = "varchar(20)")
	private String phone;
	@Column(name = "email", columnDefinition = "varchar(50)")
	private String email;
	@Column(name = "address_one", columnDefinition = "varchar(50)")
	private String addressOne;
	@Column(name = "address_two", columnDefinition = "varchar(50)")
	private String addressTwo;
	@Column(name = "address_three", columnDefinition = "varchar(50)")
	private String addressThree;
	@Column(name = "city", columnDefinition = "varchar(20)")
	private String city;
	@Column(name = "country", columnDefinition = "varchar(10)")
	private String country;
	@Column(name = "zip_code", columnDefinition = "varchar(20)")
	private String zipCode;
	@Column(name = "role_id", nullable = false)
	private Long roleId;
	@JsonIgnore
	@ToString.Exclude
	@Column(name = "hash", columnDefinition = "varchar(128)")
	private String hash;
	@JsonIgnore
	@ToString.Exclude
	@Column(name = "salt", columnDefinition = "varchar(100)")
	private String salt;
	@Column(name = "logout_dt")
	private LocalDateTime logoutDt;
	@Column(name = "created_by", columnDefinition = "varchar(50)")
	private String createdBy;
	@Column(name = "modified_by", columnDefinition = "varchar(50)")
	private String modifiedBy;

	@Column(name = "password_changed_dt")
	private LocalDateTime passwordChangedDt;

	@Builder.Default
	@Column(name = "expiry_15_days_email_sent", nullable = false)
	private boolean expiry15DaysEmailSent = false;

	@Builder.Default
	@Column(name = "expiry_7_days_email_sent", nullable = false)
	private boolean expiry7DaysEmailSent = false;

	@Builder.Default
	@Column(name = "expiry_email_sent", nullable = false)
	private boolean expiryEmailSent = false;

	@Builder.Default
	@Column(name = "email_verified", nullable = false)
	private boolean emailVerified = false;

	@Builder.Default
	@Column(name = "mobile_verified", nullable = false)
	private boolean mobileVerified = false;

	@Column(name = "email_verified_at")
	private LocalDateTime emailVerifiedAt;

	@Column(name = "mobile_verified_at")
	private LocalDateTime mobileVerifiedAt;

	@Builder.Default
	@Column(name = "otp_login_enabled", nullable = false)
	private boolean otpLoginEnabled = false;

	@Builder.Default
	@Column(name = "password_login_enabled", nullable = false)
	private boolean passwordLoginEnabled = true;

	@Column(name = "last_login_method", length = 20)
	private String lastLoginMethod;

    @Column(name = "admin_locked", nullable = false)
    private boolean adminLocked;

    @Column(name = "admin_locked_at")
    private LocalDateTime adminLockedAt;

    @Column(name = "admin_locked_by")
    private Long adminLockedBy;

    @Column(name = "admin_lock_reason", columnDefinition = "nvarchar(500)")
    private String adminLockReason;

    @Column(name = "force_password_change", nullable = false)
    private boolean forcePasswordChange;

    @Column(name = "force_password_change_at")
    private LocalDateTime forcePasswordChangeAt;

    @Column(name = "force_password_change_by")
    private Long forcePasswordChangeBy;

}
