package com.picture.picturebacked.manager.generation;

import com.picture.picturebacked.config.DouBaoConfig;
import com.volcengine.ark.runtime.model.images.generation.GenerateImagesRequest;
import com.volcengine.ark.runtime.model.images.generation.ImagesResponse;
import com.volcengine.ark.runtime.service.ArkService;
import okhttp3.ConnectionPool;
import okhttp3.Dispatcher;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

@Component
public class PictureGeneration {

    @Resource
    private DouBaoConfig douBaoConfig;
    public String generationPicture(String input) {
        //String apiKey = System.getenv("ARK_API_KEY");
        String apiKey = douBaoConfig.getApiKey();
        ConnectionPool connectionPool = new ConnectionPool(5, 1, TimeUnit.SECONDS);
        Dispatcher dispatcher = new Dispatcher();
        ArkService service = ArkService.builder().dispatcher(dispatcher).connectionPool(connectionPool).apiKey(apiKey).build();
        try {
            GenerateImagesRequest generateRequest = GenerateImagesRequest.builder()
                    .model("doubao-seedream-3-0-t2i-250415")
                    .watermark(false)
                    .prompt(input)
                    .responseFormat("url")
                    .build();
            ImagesResponse imagesResponse = service.generateImages(generateRequest);
            return imagesResponse.getData().get(0).getUrl();
        } finally {
            service.shutdownExecutor();
        }
    }
}
