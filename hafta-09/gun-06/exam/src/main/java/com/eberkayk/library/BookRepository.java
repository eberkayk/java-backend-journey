package com.eberkayk.library;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Integer> {
    boolean existsByIsbn(String isbn);

    @Query("select b from Book b join fetch b.author")
    Page<Book> findAllWithAuthor(Pageable pageable);

    List<Book> findByAuthorIdOrderByTitle(Integer authorId);

}
