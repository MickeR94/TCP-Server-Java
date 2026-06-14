package tcpclient;
import java.io.*;
import java.net.*;

public class TCPClient {
    boolean shutdown;
    Integer timeout;
    Integer limit;

    public TCPClient(boolean shutdown, Integer timeout, Integer limit) {
        this.shutdown = shutdown;
        this.timeout = timeout;
        this.limit = limit;
    }

    public byte[] askServer(String hostname, int port, byte [] toServerBytes) throws IOException {
        byte [] incomingBuffer = new byte[1024];
        //byte [] outgoingBuffer = new byte[1024];
        try (Socket clientSocket = new Socket(hostname, port)) {
            
            if(timeout != null){
                clientSocket.setSoTimeout(timeout);
            }
            //Checking if there's something to send to the server.
            if (toServerBytes != null) {
                OutputStream outToServer = clientSocket.getOutputStream();
                outToServer.write(toServerBytes);
            }
            //Close the outgoing connection, because we have sent what we had.
            if (shutdown){
                clientSocket.shutdownOutput();
            }

            ByteArrayOutputStream serverResponseBuffer = new ByteArrayOutputStream();
            InputStream inputFromServer = clientSocket.getInputStream();
            //Added a tracker. This will accumulate the processedBytes and check if it reaches the limit. Once it does, the response gets written
            int totalBytes = 0;
            int processedBytes;

            try {
                while ((processedBytes = inputFromServer.read(incomingBuffer)) != -1) {
                    //If the limit is exceeded, calculate the difference and only write that. Then end the loop.
                    // Say limit is 10 bytes, totalBytes is already at 8, processedBytes is 5. We can only add 10 - 8 = 2 bytes out of those 5 processedBytes
                    if(limit != null && totalBytes + processedBytes > limit){
                        serverResponseBuffer.write(incomingBuffer, 0, limit - totalBytes);
                        //The limit is reached, close the output.
                        break;
                    }
                    serverResponseBuffer.write(incomingBuffer, 0, processedBytes);
                    totalBytes += processedBytes;
                }
            } catch (SocketTimeoutException e) {

                clientSocket.shutdownOutput();
                return serverResponseBuffer.toByteArray();

            }
            clientSocket.close();
            return serverResponseBuffer.toByteArray();

        }
    }
}

