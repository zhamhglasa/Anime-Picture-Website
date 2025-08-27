package com.picture.picturebacked.model.dto.pictrue;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureGenerationRequest implements Serializable {
    /**
     * 输入内容
     */
    private String input;

    private static final long serialVersionUID = 1L;
}
