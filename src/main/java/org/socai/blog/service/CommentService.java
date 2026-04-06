package org.socai.blog.service;

import org.socai.blog.dto.mapper.CommentMapper;
import org.socai.blog.dto.request.CommentCreateRequest;
import org.socai.blog.dto.request.CommentUpdateRequest;
import org.socai.blog.dto.response.CommentResponse;
import org.socai.blog.dto.response.PagedResponse;
import org.socai.blog.entity.Comment;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.socai.blog.exception.ResourceNotFoundException;
import org.socai.blog.exception.UnauthorizedException;
import org.socai.blog.repository.CommentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final PostService postService;
    private final UserService userService;

    public CommentService(CommentRepository commentRepository, CommentMapper commentMapper,
                          PostService postService, UserService userService) {
        this.commentRepository = commentRepository;
        this.commentMapper = commentMapper;
        this.postService = postService;
        this.userService = userService;
    }

    public CommentResponse createComment(CommentCreateRequest request, String username) {
        Post post = postService.findPostById(request.getPostId());
        User author = userService.findByUsername(username);

        Comment comment = commentMapper.toEntity(request, post, author);
        Comment savedComment = commentRepository.save(comment);
        return commentMapper.toResponse(savedComment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CommentResponse> getCommentsByPostId(Long postId, int page, int size) {
        // Verify post exists
        postService.findPostById(postId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Comment> commentsPage = commentRepository.findByPostId(postId, pageable);

        List<CommentResponse> commentResponses = commentsPage.getContent().stream()
                .map(commentMapper::toResponse)
                .toList();

        return PagedResponse.of(
                commentResponses,
                commentsPage.getNumber(),
                commentsPage.getSize(),
                commentsPage.getTotalElements(),
                commentsPage.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public CommentResponse getCommentById(Long id) {
        Comment comment = findCommentById(id);
        return commentMapper.toResponse(comment);
    }

    @Transactional(readOnly = true)
    public Comment findCommentById(Long id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
    }

    public CommentResponse updateComment(Long id, CommentUpdateRequest request, String username) {
        Comment comment = findCommentById(id);

        // Check if the current user is the author
        if (!comment.getAuthor().getUsername().equals(username)) {
            throw new UnauthorizedException("You are not authorized to update this comment");
        }

        comment.setContent(request.getContent());
        Comment updatedComment = commentRepository.save(comment);
        return commentMapper.toResponse(updatedComment);
    }

    public void deleteComment(Long id, String username) {
        Comment comment = findCommentById(id);

        // Check if the current user is the author
        if (!comment.getAuthor().getUsername().equals(username)) {
            throw new UnauthorizedException("You are not authorized to delete this comment");
        }

        commentRepository.delete(comment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CommentResponse> getCommentsByAuthor(Long authorId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Comment> commentsPage = commentRepository.findByAuthorId(authorId, pageable);

        List<CommentResponse> commentResponses = commentsPage.getContent().stream()
                .map(commentMapper::toResponse)
                .toList();

        return PagedResponse.of(
                commentResponses,
                commentsPage.getNumber(),
                commentsPage.getSize(),
                commentsPage.getTotalElements(),
                commentsPage.getTotalPages()
        );
    }
}

