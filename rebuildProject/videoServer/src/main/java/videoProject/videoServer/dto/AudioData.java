package videoProject.videoServer.dto;

public record AudioData(
		byte[] audioByte,
		String fileName,
		String contentType) {
}