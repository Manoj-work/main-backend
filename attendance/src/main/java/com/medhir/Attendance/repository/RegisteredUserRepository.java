package com.medhir.Attendance.repository;

import com.medhir.Attendance.model.RegisteredUser;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegisteredUserRepository extends MongoRepository<RegisteredUser, String> {
    Optional<RegisteredUser> findByEmpId(String empId);

    @Query(value = "{ 'empId': { $in: ?0 } }", fields = "empId")
    List<RegisteredUser> findByEmpIdIn(List<String> empIds);
} 