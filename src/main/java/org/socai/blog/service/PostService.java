package org.socai.blog.service;

import org.socai.blog.dto.mapper.PostMapper;
import org.socai.blog.dto.request.PostCreateRequest;
import org.socai.blog.dto.request.PostUpdateRequest;
import org.socai.blog.dto.response.PagedResponse;
import org.socai.blog.dto.response.PostResponse;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.socai.blog.exception.ResourceNotFoundException;
import org.socai.blog.exception.UnauthorizedException;
import org.socai.blog.repository.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class PostService {

    private final PostRepository postRepository;
    private final PostMapper postMapper;
    private final UserService userService;

    public PostService(PostRepository postRepository, PostMapper postMapper, UserService userService) {
        this.postRepository = postRepository;
        this.postMapper = postMapper;
        this.userService = userService;
    }

    public PostResponse createPost(PostCreateRequest request, String username) {
        User author = userService.findByUsername(username);
        Post post = postMapper.toEntity(request, author);
        Post savedPost = postRepository.save(post);
        return postMapper.toResponse(savedPost);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PostResponse> getAllPosts(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> postsPage = postRepository.findAll(pageable);

        List<PostResponse> postResponses = postsPage.getContent().stream()
                .map(postMapper::toResponse)
                .toList();

        return PagedResponse.of(
                postResponses,
                postsPage.getNumber(),
                postsPage.getSize(),
                postsPage.getTotalElements(),
                postsPage.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public PostResponse getPostById(Long id) {
        Post post = findPostById(id);
        return postMapper.toResponse(post);
    }

    @Transactional(readOnly = true)
    public Post findPostById(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post", "id", id));
    }

    public PostResponse updatePost(Long id, PostUpdateRequest request, String username) {
        Post post = findPostById(id);

        // Check if the current user is the author
        if (!post.getAuthor().getUsername().equals(username)) {
            throw new UnauthorizedException("You are not authorized to update this post");
        }

        // Update fields if provided
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            post.setTitle(request.getTitle());
        }
        if (request.getContent() != null && !request.getContent().isBlank()) {
            post.setContent(request.getContent());
        }

        Post updatedPost = postRepository.save(post);
        return postMapper.toResponse(updatedPost);
    }

    public void deletePost(Long id, String username) {
        Post post = findPostById(id);

        // Check if the current user is the author
        if (!post.getAuthor().getUsername().equals(username)) {
            throw new UnauthorizedException("You are not authorized to delete this post");
        }

        postRepository.delete(post);
    }

    @Transactional(readOnly = true)
    public PagedResponse<PostResponse> getPostsByAuthor(Long authorId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> postsPage = postRepository.findByAuthorId(authorId, pageable);

        List<PostResponse> postResponses = postsPage.getContent().stream()
                .map(postMapper::toResponse)
                .toList();

        return PagedResponse.of(
                postResponses,
                postsPage.getNumber(),
                postsPage.getSize(),
                postsPage.getTotalElements(),
                postsPage.getTotalPages()
        );
    }
}

