package comp3011.assignment1.dto;

public record AudioUpload ( 
		byte[] audioByte, 
		String fileName, 
		String contentType){
}