package org.socai.blog.dto.mapper;

import org.socai.blog.dto.request.CommentCreateRequest;
import org.socai.blog.dto.response.CommentResponse;
import org.socai.blog.entity.Comment;
import org.socai.blog.entity.Post;
import org.socai.blog.entity.User;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {

    private final UserMapper userMapper;

    public CommentMapper(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public CommentResponse toResponse(Comment comment) {
        if (comment == null) {
            return null;
        }
        return CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .postId(comment.getPost().getId())
                .author(userMapper.toResponse(comment.getAuthor()))
                .createdAt(comment.getCreatedAt())
                .build();
    }

    public Comment toEntity(CommentCreateRequest request, Post post, User author) {
        return Comment.builder()
                .content(request.getContent())
                .post(post)
                .author(author)
                .build();
    }
}

