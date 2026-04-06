package org.socai.blog.dto.mapper;

import org.socai.blog.dto.request.PostCreateRequest;
import org.socai.blog.dto.response.PostResponse;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.springframework.stereotype.Component;

@Component
public class PostMapper {

    private final UserMapper userMapper;

    public PostMapper(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PostResponse toResponse(Post post) {
        if (post == null) {
            return null;
        }
        return PostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .content(post.getContent())
                .author(userMapper.toResponse(post.getAuthor()))
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .commentCount(post.getComments() != null ? post.getComments().size() : 0)
                .build();
    }

    public Post toEntity(PostCreateRequest request, User author) {
        return Post.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .author(author)
                .build();
    }
}

