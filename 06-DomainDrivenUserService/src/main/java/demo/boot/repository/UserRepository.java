package demo.boot.repository;


import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import demo.boot.model.User;

// Repository Interface - UserRepository:

@RepositoryRestResource
public interface UserRepository extends JpaRepository<User, Long> 
{
	List<User> findByUsername(String username);
	
	@Query("SELECT u FROM User u WHERE u.email.value = :email")
	List<User> findByEmail(@Param("email") String email);
	
	@Query("SELECT u FROM User u WHERE u.username LIKE %:name%")
	List<User> searchByUsername(@Param("name") String name);
	
}