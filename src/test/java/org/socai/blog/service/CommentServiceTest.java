package org.socai.blog.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.socai.blog.dto.mapper.CommentMapper;
import org.socai.blog.dto.request.CommentCreateRequest;
import org.socai.blog.dto.request.CommentUpdateRequest;
import org.socai.blog.dto.response.CommentResponse;
import org.socai.blog.dto.response.PagedResponse;
import org.socai.blog.dto.response.UserResponse;
import org.socai.blog.entity.Comment;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.socai.blog.exception.ResourceNotFoundException;
import org.socai.blog.exception.UnauthorizedException;
import org.socai.blog.repository.CommentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Comment Service Tests")
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private PostService postService;

    @Mock
    private UserService userService;

    @InjectMocks
    private CommentService commentService;

    private User testUser;
    private Post testPost;
    private Comment testComment;
    private CommentResponse testCommentResponse;
    private CommentCreateRequest createRequest;
    private CommentUpdateRequest updateRequest;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .password("encodedPassword")
                .email("test@example.com")
                .createdAt(LocalDateTime.now())
                .build();

        testPost = Post.builder()
                .id(1L)
                .title("Test Post")
                .content("Test Content")
                .author(testUser)
                .createdAt(LocalDateTime.now())
                .build();

        testComment = Comment.builder()
                .id(1L)
                .content("Test Comment")
                .post(testPost)
                .author(testUser)
                .createdAt(LocalDateTime.now())
                .build();

        UserResponse userResponse = UserResponse.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .build();

        testCommentResponse = CommentResponse.builder()
                .id(1L)
                .content("Test Comment")
                .postId(1L)
                .author(userResponse)
                .createdAt(testComment.getCreatedAt())
                .build();

        createRequest = CommentCreateRequest.builder()
                .postId(1L)
                .content("Test Comment")
                .build();

        updateRequest = CommentUpdateRequest.builder()
                .content("Updated Comment")
                .build();
    }

    @Test
    @DisplayName("Should create comment successfully")
    void shouldCreateCommentSuccessfully() {
        when(postService.findPostById(1L)).thenReturn(testPost);
        when(userService.findByUsername("testuser")).thenReturn(testUser);
        when(commentMapper.toEntity(any(CommentCreateRequest.class), any(Post.class), any(User.class)))
                .thenReturn(testComment);
        when(commentRepository.save(any(Comment.class))).thenReturn(testComment);
        when(commentMapper.toResponse(any(Comment.class))).thenReturn(testCommentResponse);

        CommentResponse result = commentService.createComment(createRequest, "testuser");

        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEqualTo("Test Comment");
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @DisplayName("Should get comments by post ID with pagination")
    void shouldGetCommentsByPostIdWithPagination() {
        Page<Comment> commentsPage = new PageImpl<>(Collections.singletonList(testComment), Pageable.ofSize(10), 1);
        when(postService.findPostById(1L)).thenReturn(testPost);
        when(commentRepository.findByPostId(anyLong(), any(Pageable.class))).thenReturn(commentsPage);
        when(commentMapper.toResponse(any(Comment.class))).thenReturn(testCommentResponse);

        PagedResponse<CommentResponse> result = commentService.getCommentsByPostId(1L, 0, 10);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Should get comment by ID")
    void shouldGetCommentById() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));
        when(commentMapper.toResponse(any(Comment.class))).thenReturn(testCommentResponse);

        CommentResponse result = commentService.getCommentById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw exception when comment not found")
    void shouldThrowExceptionWhenCommentNotFound() {
        when(commentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.getCommentById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should update comment successfully")
    void shouldUpdateCommentSuccessfully() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));
        when(commentRepository.save(any(Comment.class))).thenReturn(testComment);
        when(commentMapper.toResponse(any(Comment.class))).thenReturn(testCommentResponse);

        CommentResponse result = commentService.updateComment(1L, updateRequest, "testuser");

        assertThat(result).isNotNull();
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @DisplayName("Should throw exception when updating comment by non-author")
    void shouldThrowExceptionWhenUpdatingCommentByNonAuthor() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));

        assertThatThrownBy(() -> commentService.updateComment(1L, updateRequest, "otheruser"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("Should delete comment successfully")
    void shouldDeleteCommentSuccessfully() {
        when(commentRepository.findById(1L)).thenReturn(Optional.of(testComment));
        doNothing().when(commentRepository).delete(any(Comment.class));

        commentService.deleteComment(1L, "testuser");

        verify(commentRepository).delete(testComment);
    }
}

