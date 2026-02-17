package com.example.demo;

import com.example.demo.db.Book;
import com.example.demo.db.BookRepository;
import com.example.demo.google.GoogleBook;
import com.example.demo.google.GoogleBookService;
import com.example.demo.google.GoogleVolume;

import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
public class BookController {
    private final BookRepository bookRepository;
    private final GoogleBookService googleBookService;

    @Autowired
    public BookController(BookRepository bookRepository, GoogleBookService googleBookService) {
        this.bookRepository = bookRepository;
        this.googleBookService = googleBookService;
    }

    @GetMapping("/books")
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    @GetMapping("/google")
    public GoogleBook searchGoogleBooks(@RequestParam("q") String query,
                                        @RequestParam(value = "maxResults", required = false) Integer maxResults,
                                        @RequestParam(value = "startIndex", required = false) Integer startIndex) {
        return googleBookService.searchBooks(query, maxResults, startIndex);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Book> getBookById(@PathVariable String id) {
        return bookRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping("/{googleId}")
    public ResponseEntity<?> addBookFromGoogle(@PathVariable String googleId) {

        GoogleVolume volume = googleBookService.getBookById(googleId);

        if (volume == null ||
            volume.volumeInfo() == null ||
            volume.volumeInfo().title() == null) {

            return ResponseEntity.badRequest()
                    .body("Invalid Google Book ID");
        }

        if (bookRepository.existsById(googleId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Book already exists");
        }

        String firstAuthor = null;
        if (volume.volumeInfo().authors() != null &&
            !volume.volumeInfo().authors().isEmpty()) {

            firstAuthor = volume.volumeInfo().authors().get(0);
        }

        Book book = new Book(
                volume.id(),
                volume.volumeInfo().title(),
                firstAuthor,
                volume.volumeInfo().pageCount()
        );

        Book saved = bookRepository.save(book);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
