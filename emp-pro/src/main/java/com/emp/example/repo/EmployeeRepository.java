package com.emp.example.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.emp.example.entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
}
