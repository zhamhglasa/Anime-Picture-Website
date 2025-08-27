package com.picture.picturebacked.manager.generation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PictureGenerationTest {

    @Resource
    private PictureGeneration pictureGeneration;
    @Test
    void generationPicture() {
        String imageJson = pictureGeneration.generationPicture("生成一张海边动漫图片");
        System.out.println(imageJson);
    }
}