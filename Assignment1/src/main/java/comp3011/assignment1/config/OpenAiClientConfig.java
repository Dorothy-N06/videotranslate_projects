package comp3011.assignment1.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;



@Configuration
public class OpenAiClientConfig {
	@Bean
 RestClient openAiRestClient(RestClient.Builder restClientBuilder, OpenAiProperties openAiProperties) {
		
		PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
		connectionManager.setMaxTotal(250);
		connectionManager.setDefaultMaxPerRoute(250);
		
		CloseableHttpClient httpClient = HttpClients.custom()
				.setConnectionManager(connectionManager)
				.build();
		HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
		factory.setConnectionRequestTimeout(5000);
		factory.setReadTimeout(9000);
		RestClient client = restClientBuilder.baseUrl(openAiProperties.getBaseUrl())
				.requestFactory(factory)
				.defaultHeader("Authorization", "Bearer " + openAiProperties.getApiKey()).build();
		return client;
	}

}