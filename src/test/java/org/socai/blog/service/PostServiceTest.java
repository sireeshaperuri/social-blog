package org.socai.blog.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.socai.blog.dto.mapper.PostMapper;
import org.socai.blog.dto.request.PostCreateRequest;
import org.socai.blog.dto.request.PostUpdateRequest;
import org.socai.blog.dto.response.PagedResponse;
import org.socai.blog.dto.response.PostResponse;
import org.socai.blog.dto.response.UserResponse;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.socai.blog.exception.ResourceNotFoundException;
import org.socai.blog.exception.UnauthorizedException;
import org.socai.blog.repository.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Post Service Tests")
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostMapper postMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private PostService postService;

    private User testUser;
    private Post testPost;
    private PostResponse testPostResponse;
    private PostCreateRequest createRequest;
    private PostUpdateRequest updateRequest;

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
                .updatedAt(LocalDateTime.now())
                .build();

        UserResponse userResponse = UserResponse.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .build();

        testPostResponse = PostResponse.builder()
                .id(1L)
                .title("Test Post")
                .content("Test Content")
                .author(userResponse)
                .createdAt(testPost.getCreatedAt())
                .updatedAt(testPost.getUpdatedAt())
                .commentCount(0)
                .build();

        createRequest = PostCreateRequest.builder()
                .title("Test Post")
                .content("Test Content")
                .build();

        updateRequest = PostUpdateRequest.builder()
                .title("Updated Title")
                .content("Updated Content")
                .build();
    }

    @Test
    @DisplayName("Should create post successfully")
    void shouldCreatePostSuccessfully() {
        when(userService.findByUsername("testuser")).thenReturn(testUser);
        when(postMapper.toEntity(any(PostCreateRequest.class), any(User.class))).thenReturn(testPost);
        when(postRepository.save(any(Post.class))).thenReturn(testPost);
        when(postMapper.toResponse(any(Post.class))).thenReturn(testPostResponse);

        PostResponse result = postService.createPost(createRequest, "testuser");

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Test Post");
        verify(postRepository).save(any(Post.class));
    }

    @Test
    @DisplayName("Should get all posts with pagination")
    void shouldGetAllPostsWithPagination() {
        Page<Post> postsPage = new PageImpl<>(Collections.singletonList(testPost), Pageable.ofSize(10), 1);
        when(postRepository.findAll(any(Pageable.class))).thenReturn(postsPage);
        when(postMapper.toResponse(any(Post.class))).thenReturn(testPostResponse);

        PagedResponse<PostResponse> result = postService.getAllPosts(0, 10);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("Should get post by ID")
    void shouldGetPostById() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(testPost));
        when(postMapper.toResponse(any(Post.class))).thenReturn(testPostResponse);

        PostResponse result = postService.getPostById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should throw exception when post not found")
    void shouldThrowExceptionWhenPostNotFound() {
        when(postRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.getPostById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should update post successfully")
    void shouldUpdatePostSuccessfully() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(testPost));
        when(postRepository.save(any(Post.class))).thenReturn(testPost);
        when(postMapper.toResponse(any(Post.class))).thenReturn(testPostResponse);

        PostResponse result = postService.updatePost(1L, updateRequest, "testuser");

        assertThat(result).isNotNull();
        verify(postRepository).save(any(Post.class));
    }

    @Test
    @DisplayName("Should throw exception when updating post by non-author")
    void shouldThrowExceptionWhenUpdatingPostByNonAuthor() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(testPost));

        assertThatThrownBy(() -> postService.updatePost(1L, updateRequest, "otheruser"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("Should delete post successfully")
    void shouldDeletePostSuccessfully() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(testPost));
        doNothing().when(postRepository).delete(any(Post.class));

        postService.deletePost(1L, "testuser");

        verify(postRepository).delete(testPost);
    }
}

