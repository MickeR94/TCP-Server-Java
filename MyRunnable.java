import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import tcpclient.TCPClient;

public class MyRunnable implements Runnable {
    //Intatiate the Socket
    private Socket clientSocket;

    //The MyRunnable constructor, gets clientSocket
    public MyRunnable(Socket clientSocket) {
        this.clientSocket = clientSocket;
    }

    @Override
    public void run() {
        while (true) {
            try {
                InputStream inputStream = clientSocket.getInputStream();
                OutputStream output = clientSocket.getOutputStream();
                byte[] buffer = new byte[1024];
                int bytesRead = inputStream.read(buffer);

                if (bytesRead == -1) {
                    clientSocket.close();
                    return;
                }

                String request = new String(buffer, 0, bytesRead, StandardCharsets.UTF_8);

                if (!request.startsWith("GET /ask") || !request.endsWith("HTTP/1.1")) {
                    String sendError = "400 Bad Request";
                    output.write("HTTP/1.1 400 Bad Request\r\n".getBytes());
                    output.write("Content-Type: text/plain\r\n".getBytes());
                    output.write(("Content-Length: " + sendError.length() + "\r\n").getBytes());
                    output.write("\r\n".getBytes());
                    output.write(sendError.getBytes());
                    output.flush();
                } else {
                    //Instantiating these. The values these get will be passed into TCPClient.askServer(hostname, port, query);
                    String hostname = null;
                    int incomingPort = -1;
                    //Data to send to the server
                    String string = null;
                    boolean shutdown = true;
                    Integer limit = null;
                    Integer timeout = null;

                    String[] queryParameters = request.split("\\?");

                    if (queryParameters.length > 1) {
                        String query = queryParameters[1].split(" ")[0];
                        String[] parameterPairs = query.split("&");
                        for (int i = 0; i < parameterPairs.length; i++) {
                            String pair = (parameterPairs[i]);
                            String[] parameterSplit = pair.split("=");
                            String key = URLDecoder.decode(parameterSplit[0], StandardCharsets.UTF_8);
                            String value;
                            if (parameterSplit.length > 1) {
                                value = URLDecoder.decode(parameterSplit[1], StandardCharsets.UTF_8);
                            } else {
                                value = "";
                            }
                            //Setting hostname to the value we got in parameterSplit
                            if (key.equals("hostname")) {
                                hostname = value;
                            } else if (key.equals("port")) {
                                try {
                                    incomingPort = Integer.parseInt(value);
                                    System.out.println("Kollar om vi har port i URL: " + incomingPort);
                                } catch (NumberFormatException e) {
                                    incomingPort = -1;
                                }

                            } else if (key.equals("string")) {
                                string = value;
                            } else if (key.equals("shutdown")) {
                                shutdown = Boolean.parseBoolean(value);
                                System.out.println("Kollar om vi har shutdown i URL: " + shutdown);
                            } else if (key.equals("limit")) {
                                try {
                                    limit = Integer.parseInt(value);
                                    System.out.println("Kollar om vi har limit i URL: " + limit);
                                } catch (NumberFormatException e) {
                                    limit = null;
                                }
                            } else if (key.equals("timeout")) {
                                try {
                                    timeout = Integer.parseInt(value);
                                    System.out.println("Kollar om vi har timeout i URL: " + timeout);
                                } catch (NumberFormatException e) {
                                    timeout = null;
                                }

                            }
                        }
                    }
                    if (hostname == null || incomingPort <= 0) {
                        String errorMessage = "400 Bad Request";
                        output.write("HTTP/1.1 400 Bad Request\r\n".getBytes());
                        output.write("Content-Type: text/plain\r\n".getBytes());
                        output.write(("Content-Length: " + errorMessage.length() + "\r\n").getBytes());
                        output.write("\r\n\r\n".getBytes());
                        output.write(errorMessage.getBytes());
                        output.flush();
                    } else {
                        byte[] stringByteArray;
                        if (string != null) {
                            stringByteArray = string.getBytes();
                        } else {
                            stringByteArray = new byte[0];
                        }
                        TCPClient tcpClient = new TCPClient(shutdown, timeout, limit);
                        byte[] serverResponse = tcpClient.askServer(hostname, incomingPort, stringByteArray);
                        output.write("HTTP/1.1 200 OK\r\n".getBytes());
                        output.write("Content-Type: text/plain\r\n".getBytes());
                        output.write(("Content-Length: " + serverResponse.length + "\r\n").getBytes());
                        output.write("\r\n\r\n".getBytes());
                        //This one gives the "body"
                        output.write(serverResponse);
                    }
                }
            } catch (IOException e) {
                System.out.println("Error in MyRunnable: " + e.getMessage());
            }

        }
    }

}
