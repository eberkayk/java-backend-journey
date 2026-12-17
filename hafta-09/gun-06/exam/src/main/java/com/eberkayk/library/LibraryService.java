package com.eberkayk.library;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class LibraryService {
    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;

    public LibraryService(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
    }

    public Author createAuthor(String name) {
        Author author = new Author(name);
        authorRepository.save(author);
        return author;
    }

    public Book createBook(String title, String isbn, int authorId) {
        Optional<Author> author = authorRepository.findById(authorId);
        if (author.isEmpty()) {
            throw new AuthorNotFoundException(authorId);
        }
        if (bookRepository.existsByIsbn(isbn)) {
            throw new DuplicateIsbnException(isbn);
        }

        Book book = new Book(title, isbn, author.get());
        return bookRepository.save(book);
    }

    public Page<Book> findBooks(Pageable pageable) {
        return bookRepository.findAllWithAuthor(pageable);
    }

    List<Book> findBooksByAuthor(int authorId) {
        Optional<Author> author = authorRepository.findById(authorId);
        if (author.isEmpty()) {
            throw new AuthorNotFoundException(authorId);
        }
        return bookRepository.findByAuthorIdOrderByTitle(authorId);
    }
}
