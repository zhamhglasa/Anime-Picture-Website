package com.picture.picturebacked.model.dto.pictrue;


import lombok.Data;

@Data
public class UploadPictureRequest {

    /**
     * 图片id(用于修改)
     */
    private Long id;

    private String fileUrl;

    private String picName;

    private Long spaceId;

    private static final long serialVersionUID = 1L;


}
