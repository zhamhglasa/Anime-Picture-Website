package com.picture.picturebacked.model.dto.pictrue;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;

@Data
public class DeletePictureRequest implements Serializable {
    /**
     * 图片id(用于删除)
     */
    private Long id;

    private static final long serialVersionUID = 1L;
}
