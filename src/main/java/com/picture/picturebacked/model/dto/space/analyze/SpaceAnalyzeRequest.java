package com.picture.picturebacked.model.dto.space.analyze;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;

@Data
public class SpaceAnalyzeRequest implements Serializable {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spaceId;

    /**
     * 查询公共空间
     */
    private boolean queryPublic;

    /**
     * 查询所有空间
     */
    private boolean queryAll;
    private static final long serialVersionUID = 1L;
}
