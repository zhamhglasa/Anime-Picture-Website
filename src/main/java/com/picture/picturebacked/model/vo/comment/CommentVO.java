package com.picture.picturebacked.model.vo.comment;


import com.picture.picturebacked.model.entity.Comment;
import lombok.Data;

import java.io.Serializable;

@Data
public class CommentVO implements Serializable {


    /**
     * 评论id
     */
    private Long id;

    /**
     * 图片 id
     */
    private Long picId;

    /**
     * 创建用户 id
     */
    private Long userId;

    /**
     * 评论内容
     */
    private String commentText;


    private static final long serialVersionUID = 1L;

    public static Comment voToObj(CommentVO commentVO) {
        if (commentVO == null) {
            return null;
        }
        Comment comment = new Comment();
        comment.setId(commentVO.getId());
        comment.setPicId(commentVO.getPicId());
        comment.setUserId(commentVO.getUserId());
        comment.setCommentText(commentVO.getCommentText());
        return comment;
    }

    public static CommentVO objToVo(Comment comment) {
        if (comment == null) {
            return null;
        }
        CommentVO commentVO = new CommentVO();
        commentVO.setId(comment.getId());
        commentVO.setPicId(comment.getPicId());
        commentVO.setUserId(comment.getUserId());
        commentVO.setCommentText(comment.getCommentText());
        return commentVO;
    }
}
