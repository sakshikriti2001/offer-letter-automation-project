package com.oit.skillportal.config;

import com.amazonaws.auth.*;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class AwsS3Config {

	@Value("${aws.s3.bucketName}")
	private String bucketName;

	@Value("${cloud.aws.regions.static}")
	private String region;

	@Value("${aws.s3.accessKey}")
	private String accessKey;

	@Value("${aws.s3.secretKey}")
	private String secretKey;

	@Value("${aws.s3.endpointUrl}")
	private String endPointUrl;

	public AmazonS3 generateS3client() {
		log.info("AwsS3Config : generateS3client() - region: {}, bucket: {}", region, bucketName);
		log.info("AwsS3Config : generateS3client() - endPointUrl: {}", endPointUrl);

		BasicAWSCredentials awsCreds = new BasicAWSCredentials(accessKey, secretKey);

		return AmazonS3ClientBuilder.standard()
				.withEndpointConfiguration(
						new AwsClientBuilder.EndpointConfiguration(endPointUrl, region)
				)
				.withCredentials(new AWSStaticCredentialsProvider(awsCreds))
				.build();
	}

}
