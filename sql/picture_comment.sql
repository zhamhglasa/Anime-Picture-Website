-- 图片表
create table if not exists comment
(
    id          bigint auto_increment comment '评论id' primary key,
    picId       bigint                             not null comment '图片 id',
    userId      bigint                             not null comment '创建用户 id',
    commentText varchar(512)                       null comment '评论内容',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime    datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    INDEX idx_picId (picId)   -- 提升基于图片id的查询效率
) comment '图片' collate = utf8mb4_unicode_ci;