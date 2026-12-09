package com.kharcha.kharcha.category;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("select c from Category c where c.userId is null or c.userId = :userId order by c.name")
    List<Category> findAccessible(@Param("userId") Long userId);

    @Query("select c from Category c where c.id = :id and (c.userId is null or c.userId = :userId)")
    Optional<Category> findAccessibleById(@Param("id") Long id, @Param("userId") Long userId);

    @Query("select count(c) > 0 from Category c " +
            "where lower(c.name) = lower(:name) and (c.userId is null or c.userId = :userId)")
    boolean nameTaken(@Param("name") String name, @Param("userId") Long userId);
}