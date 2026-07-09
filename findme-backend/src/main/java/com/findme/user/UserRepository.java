package com.findme.user;

import com.findme.user.entity.Role;
import com.findme.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailAndCompanyIdAndDeletedFalse(String email, UUID companyId);

    Optional<User> findByEmailAndDeletedFalse(String email);

    Optional<User> findByIdAndDeletedFalse(UUID id);

    Optional<User> findByMobileAndCompanyIdAndDeletedFalse(String mobile, UUID companyId);

    boolean existsByEmailAndCompanyIdAndDeletedFalse(String email, UUID companyId);

    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND u.deleted = false")
    Page<User> findAllByCompanyId(@Param("companyId") UUID companyId, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND u.role = :role AND u.deleted = false")
    Page<User> findAllByCompanyIdAndRole(@Param("companyId") UUID companyId,
                                          @Param("role") Role role,
                                          Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND u.branchId = :branchId AND u.deleted = false")
    Page<User> findAllByCompanyIdAndBranchId(@Param("companyId") UUID companyId,
                                              @Param("branchId") UUID branchId,
                                              Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.company.id = :companyId AND u.deleted = false " +
           "AND (LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR u.mobile LIKE CONCAT('%', :search, '%'))")
    Page<User> searchByCompanyId(@Param("companyId") UUID companyId,
                                  @Param("search") String search,
                                  Pageable pageable);

    long countByCompanyIdAndDeletedFalse(UUID companyId);

    long countByCompanyIdAndRoleAndDeletedFalse(UUID companyId, Role role);

    @Query(value = "SELECT COUNT(*) FROM employee_roles WHERE employee_id = :userId", nativeQuery = true)
    long countEmployeeRolesByUserId(@Param("userId") UUID userId);

    @Query(value = "SELECT DISTINCT p.code FROM permissions p " +
                   "JOIN role_permissions rp ON rp.permission_id = p.id " +
                   "JOIN employee_roles er ON er.role_id = rp.role_id " +
                   "WHERE er.employee_id = :userId AND p.is_deleted = false", nativeQuery = true)
    java.util.List<String> findPermissionsFromRolesByUserId(@Param("userId") UUID userId);

    @Query(value = "SELECT p.code FROM permissions p " +
                   "JOIN employee_permissions ep ON ep.permission_id = p.id " +
                   "WHERE ep.employee_id = :userId AND ep.is_granted = true AND p.is_deleted = false", nativeQuery = true)
    java.util.List<String> findGrantedPermissionsByUserId(@Param("userId") UUID userId);

    @Query(value = "SELECT p.code FROM permissions p " +
                   "JOIN employee_permissions ep ON ep.permission_id = p.id " +
                   "WHERE ep.employee_id = :userId AND ep.is_granted = false AND p.is_deleted = false", nativeQuery = true)
    java.util.List<String> findDeniedPermissionsByUserId(@Param("userId") UUID userId);
}
