package com.oit.skillportal.service;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.HttpMethod;
import com.amazonaws.SdkClientException;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.GeneratePresignedUrlRequest;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectInputStream;
import com.amazonaws.util.IOUtils;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import com.oit.skillportal.config.AwsS3Config;
import com.oit.skillportal.constants.S3BucketDirs;
import com.oit.skillportal.utility.CommonUtils;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URL;
import java.time.Instant;

@Component
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
public class UploadService {

	@Autowired
	private AwsS3Config awsS3Config;

	@Value("${application.name.aws.upload}")
	private String applicationName;

	@Value("${aws.s3.bucketName}")
	private String bucketName;

	@Value("${spring.servlet.multipart.max-request-size}")
	private String multipartSize;

	
	public static final String OFFER_LETTER_FOLDER="/offer-letter/";
	public static final String RESUME_FOLDER="/resume/";
	public static final String FEEDBACK_FOLDER="/feedback/";
	public static final String TEMPLATES_FOLDER="/templates/";
	public static final String GENERATED_OFFER_LETTERS="/generated_offer_letters/";

	/**
	 *
	 * @param multipartFile
	 * @return url
	 */
	public String uploadTemplate(MultipartFile multipartFile) {
		String url = "";
		File file = null;
		try {
			Long filesize = ((multipartFile.getSize()) / 1048576);
			String filesizeString = filesize.toString() + "MB";
			file = convertMultiPartToFile(multipartFile);
			if (multipartSize.compareTo(filesizeString) < 0 || multipartSize.compareTo(filesizeString) == 0 || multipartSize.compareTo(filesizeString) > 0) {
				file = convertMultiPartToFile(multipartFile);
				String directory = applicationName + TEMPLATES_FOLDER;
				String fileName = directory + multipartFile.getOriginalFilename().replace(" ", "_");
				url = uploadFileTos3bucket(fileName, file);
			} else {
				System.out.println("File too Large : max size " + multipartSize);
			}
		} catch (Exception e) {
			log.error("Something went wrong while uploading file to S3: Exception={}, Message={}",
					e.getClass().getName(), e.getMessage());
		} finally {
			if (file != null) {
				log.info("File deleted Successfully {}", file.delete());
			} else {
				log.error("File failure of deletion ");
			}
		}

		return url;
	}

	/**
	 * 
	 * @param file Java.io.File
	 * @param s3BucketDir S3BucketDirs directory in S3 bucket
	 * @return String
	 */
	public String uploadOfferLetter(File file, S3BucketDirs s3BucketDir) {
		String url = "";
		try {
			long fileSizeInBytes = file.length(); // returns size in bytes
			long filesize = fileSizeInBytes / (1024 * 1024);

			String filesizeString = filesize + "MB";
			if (multipartSize.compareTo(filesizeString) < 0 || multipartSize.compareTo(filesizeString) == 0 || multipartSize.compareTo(filesizeString) > 0) {
				String directory = applicationName + s3BucketDir.getDirName();
				String fileName = directory + file.getName().replace(" ", "_");
				url = uploadFileTos3bucket(fileName, file);
			} else {
				log.error("File too Large : max size {} ", multipartSize);
			}
		} catch (Exception e) {
			log.error("Something went wrong while uploading file to S3: Exception={}, Message={}", e.getClass().getName(), e.getMessage());
		} finally {
			if (file != null) {
				log.info("File deleted Successfully {}", file.delete());
			} else {
				log.error("File failure of deletion ");
			}
		}

		return url;
	}

	/**
	 * 
	 * @param file
	 * @return
	 * @throws IOException
	 */
	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		if (file != null) {
			File convertedFile = new File(file.getOriginalFilename());
			try (FileOutputStream fos = new FileOutputStream(convertedFile);){
				fos.write(file.getBytes());
		    }
			return convertedFile;
		}
		throw new IllegalArgumentException("file or fileName cannot be null");
	}

	/**
	 * 
	 * @param suffix
	 * @return
	 */
	public String generateFileNameRandom(String suffix) {
		return CommonUtils.getUUID() + suffix;
	}

	/**
	 * 
	 * @param fileName
	 * @param file
	 * @return
	 */
	private String uploadFileTos3bucket(String fileName, File file) {
		log.info("UploadService : uploadFileTos3bucket() 1");
		String url = "";
		AmazonS3 s3client = awsS3Config.generateS3client();
		try {
			log.info("UploadService : uploadFileTos3bucket() 2");
			s3client.putObject(bucketName, fileName, file);
			log.info("UploadService : uploadFileTos3bucket() 3");
			url = s3client.getUrl(bucketName, fileName).toString();
			log.info(">>>>>>>>>uploaded at >>>>>>>>>>>> {}", url);
		} catch (AmazonServiceException oe) {
			log.error("Error Message:Aws " + oe.fillInStackTrace());

		} catch (SdkClientException ce) {
			log.error("Error Message: sdk " + ce.fillInStackTrace());

		} catch (Throwable e) {
			log.error("Caught Exception:" + e.fillInStackTrace());

		} finally {
			s3client.shutdown();
		}
		return url;
	}

	/**
	 *
	 * @param suffix
	 * @param multipartFile
	 * @return
	 */
	public String uploadFeedback(String suffix, MultipartFile multipartFile) {
		log.info("UploadService: uploadFeedback()");
		String url = "";
		File file = null;
		try {
			Long filesize = ((multipartFile.getSize()) / 1048576);
			String filesizeString = filesize.toString() + "MB";
			file = convertMultiPartToFile(multipartFile);
			if (multipartSize.compareTo(filesizeString) < 0 || multipartSize.compareTo(filesizeString) == 0 || multipartSize.compareTo(filesizeString) > 0) {

				file = convertMultiPartToFile(multipartFile);
				String directory = applicationName + OFFER_LETTER_FOLDER;

				String fileName = directory + multipartFile.getOriginalFilename().replace(" ", "_");

				url = uploadFileTos3bucket(fileName, file);
			} else {
				System.out.println("File too Large : max size " + multipartSize);
			}

		} catch (Exception e) {
			log.error("Something went wrong while uploading file to S3: Exception={}, Message={}",
					e.getClass().getName(), e.getMessage());
		} finally {
			if (file != null) {
				log.info("File deleted Successfully {}", file.delete());
			} else {
				log.error("File failure of deletion ");
			}
		}

		return url;
	}

	/**
	 *
	 * @param suffix
	 * @param multipartFile
	 * @return
	 */
	public String uploadResume(String suffix, MultipartFile multipartFile) {

		String url = "";
		File file = null;
		try {
			Long filesize = ((multipartFile.getSize()) / 1048576);
			String filesizeString = filesize.toString() + "MB";
			file = convertMultiPartToFile(multipartFile);
			if (multipartSize.compareTo(filesizeString) < 0 || multipartSize.compareTo(filesizeString) == 0 || multipartSize.compareTo(filesizeString) > 0) {

				file = convertMultiPartToFile(multipartFile);
				String directory = applicationName + OFFER_LETTER_FOLDER;

				String fileName = directory + multipartFile.getOriginalFilename().replace(" ", "_");

				url = uploadFileTos3bucket(fileName, file);
			} else {
				System.out.println("File too Large : max size " + multipartSize);
			}

		} catch (Exception e) {
			log.error("Something went wrong while uploading file to S3: Exception={}, Message={}",
					e.getClass().getName(), e.getMessage());
		} finally {
			if (file != null) {
				log.info("File deleted Successfully {}", file.delete());
			} else {
				log.error("File failure of deletion ");
			}
		}

		return url;
	}

	public String uploadMedia(String suffix, MultipartFile multipartFile) {
		log.info("UploadService: uploadMedia()");
		String url = "";
		File file = null;
		try {
			Long filesize = ((multipartFile.getSize()) / 1048576);
			String filesizeString = filesize.toString() + "MB";
			file = convertMultiPartToFile(multipartFile);
			if (multipartSize.compareTo(filesizeString) < 0 || multipartSize.compareTo(filesizeString) == 0 || multipartSize.compareTo(filesizeString) > 0) {

				file = convertMultiPartToFile(multipartFile);
				String directory = applicationName + OFFER_LETTER_FOLDER;

				String fileName = directory + multipartFile.getOriginalFilename().replace(" ", "_");

				url = uploadFileTos3bucket(fileName, file);
			} else {
				System.out.println("File too Large : max size " + multipartSize);
			}

		} catch (Exception e) {
			log.error("Something went wrong while uploading file to S3: Exception={}, Message={}",
					e.getClass().getName(), e.getMessage());
		} finally {
			if (file != null) {
				log.info("File deleted Successfully {}", file.delete());
			} else {
				log.error("File failure of deletion ");
			}
		}

		return url;
	}

	/**
	 * 
	 * @param fileName
	 * @return
	 */

	public byte[] downloadResume(String fileName) {
		log.info("UploadService : downloadResume()");
		String key = applicationName + OFFER_LETTER_FOLDER + fileName;

		AmazonS3 s3client = awsS3Config.generateS3client();
		S3Object s3Object = s3client.getObject(bucketName, key);
		S3ObjectInputStream inputStream = s3Object.getObjectContent();
		try {
			return IOUtils.toByteArray(inputStream);
		} catch (IOException e) {
			log.error("UploadService : downloadResume() :error", e.fillInStackTrace());
		}
		return "".getBytes();
	}
	

	/**
	 * 
	 */
	public String getMediaURL(String fileName) {

		String objectKey = applicationName + OFFER_LETTER_FOLDER + fileName;
		java.util.Date expiration = new java.util.Date();
		long expTimeMillis = Instant.now().toEpochMilli();
		expTimeMillis += 1000 * 60 * 60 * 30;
		expiration.setTime(expTimeMillis);

		AmazonS3 s3client = awsS3Config.generateS3client();

		GeneratePresignedUrlRequest generatePresignedUrlRequest = new GeneratePresignedUrlRequest(bucketName, objectKey)
				.withMethod(HttpMethod.GET).withExpiration(expiration);
		URL url = s3client.generatePresignedUrl(generatePresignedUrlRequest);

		return url.toString();
	}

	/**
	 * 
	 * @param fileName
	 * @return
	 */
	public String deleteResume(String fileName) {
		log.info("UploadService : deleteResume()");
		String key = applicationName + OFFER_LETTER_FOLDER + fileName;
		AmazonS3 s3client = awsS3Config.generateS3client();
		s3client.deleteObject(bucketName, key);
		return fileName + " deleted.";
	}


	public byte[] downloadMedia(String fileName) {
		log.info("UploadService : downloadMedia()");
		String key = applicationName + OFFER_LETTER_FOLDER + fileName;

		AmazonS3 s3client = awsS3Config.generateS3client();
		S3Object s3Object = s3client.getObject(bucketName, key);
		S3ObjectInputStream inputStream = s3Object.getObjectContent();
		try {
			return IOUtils.toByteArray(inputStream);
		} catch (IOException e) {
			log.error("UploadService : downloadResume() :error", e.fillInStackTrace());
		}
		return "".getBytes();
	}

	public File downloadFileFromUrl(String fileUrl) throws IOException {
		// Extract file name from URL
		String fileName = fileUrl.substring(fileUrl.lastIndexOf('/') + 1);

		// Extract S3 key by removing the bucket URL prefix
		// Expected pattern: https://<bucket-name>.s3.<region>.amazonaws.com/<key>
		URL url = new URL(fileUrl);
		String s3Key = url.getPath().substring(1); // remove leading "/"

		AmazonS3 s3client = awsS3Config.generateS3client();
		S3Object s3Object = s3client.getObject(bucketName, s3Key);
		S3ObjectInputStream inputStream = s3Object.getObjectContent();

		// Create a temp file with .docx extension
		File tempFile = File.createTempFile(fileName.replace(".docx", ""), ".docx");

		try (FileOutputStream fos = new FileOutputStream(tempFile)) {
			IOUtils.copy(inputStream, fos);
		}

		return tempFile;
	}


}
