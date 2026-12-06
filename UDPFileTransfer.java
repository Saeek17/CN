import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Scanner;

public class UDPFileTransfer {
   static final int PORT = 5000;
   static final int CHUNK_SIZE = 1200;
   static final int TIMEOUT = 1000;
   static final int MAX_RETRIES = 5;
   static final short MAGIC = 21828;
   static final byte VERSION = 1;
   static final byte TYPE_TEXT = 1;
   static final byte TYPE_AUDIO = 2;
   static final byte TYPE_VIDEO = 3;
   static final byte DATA_PACKET = 1;
   static final byte ACK_PACKET = 2;

   public UDPFileTransfer() {
   }

   public static void main(String[] var0) {
      if (var0.length == 0) {
         System.out.println("Usage:");
         System.out.println();
         System.out.println("Receiver:");
         System.out.println("java UDPFileTransfer receiver");
         System.out.println();
         System.out.println("Sender:");
         System.out.println("java UDPFileTransfer sender");
      } else {
         try {
            if (var0[0].equalsIgnoreCase("receiver")) {
               startReceiver();
            } else if (var0[0].equalsIgnoreCase("sender")) {
               startSender();
            } else {
               System.out.println("Invalid mode.");
               System.out.println("Use: receiver OR sender");
            }
         } catch (Exception var2) {
            System.out.println("Error: " + var2.getMessage());
            var2.printStackTrace();
         }

      }
   }

   static void startReceiver() throws Exception {
      Scanner var0 = new Scanner(System.in);
      System.out.println("======================================");
      System.out.println("       UDP FILE RECEIVER");
      System.out.println("======================================");
      System.out.print("Enter output directory: ");
      String var1 = var0.nextLine().trim();
      File var2 = new File(var1);
      if (!var2.exists()) {
         var2.mkdirs();
      }

      DatagramSocket var3 = new DatagramSocket(5000);
      System.out.println();
      System.out.println("Receiver started.");
      System.out.println("Listening on UDP port: 5000");
      System.out.println("Waiting for file...");
      System.out.println();
      HashMap var4 = new HashMap();
      String var5 = null;
      long var6 = 0L;
      int var8 = 0;
      boolean var9 = false;
      boolean var10 = false;

      while(!var10) {
         byte[] var11 = new byte['\uffff'];
         DatagramPacket var12 = new DatagramPacket(var11, var11.length);
         var3.receive(var12);
         ByteBuffer var13 = ByteBuffer.wrap(var12.getData(), 0, var12.getLength());
         short var14 = var13.getShort();
         if (var14 != 21828) {
            System.out.println("Invalid packet received.");
         } else {
            byte var15 = var13.get();
            byte var16 = var13.get();
            if (var16 != 2) {
               byte var17 = var13.get();
               int var18 = var13.getInt();
               int var19 = var13.getInt();
               long var20 = var13.getLong();
               short var22 = var13.getShort();
               short var23 = var13.getShort();
               if (var22 > 0) {
                  byte[] var24 = new byte[var22];
                  var13.get(var24);
                  var5 = new String(var24, StandardCharsets.UTF_8);
               }

               byte[] var32 = new byte[var23];
               var13.get(var32);
               if (var5 != null) {
               }

               var8 = var19;
               if (!var4.containsKey(var18)) {
                  var4.put(var18, var32);
                  System.out.println("Received packet " + (var18 + 1) + "/" + var19 + " | " + var23 + " bytes");
               }

               sendAck(var3, var12.getAddress(), var12.getPort(), var18);
               if (var4.size() == var19) {
                  System.out.println();
                  System.out.println("All packets received.");
                  System.out.println("Reconstructing file...");
                  File var25 = new File(var2, var5);
                  FileOutputStream var26 = new FileOutputStream(var25);

                  try {
                     for(int var27 = 0; var27 < var8; ++var27) {
                        byte[] var28 = (byte[])var4.get(var27);
                        if (var28 == null) {
                           throw new IOException("Missing packet: " + var27);
                        }

                        var26.write(var28);
                     }
                  } catch (Throwable var30) {
                     try {
                        var26.close();
                     } catch (Throwable var29) {
                        var30.addSuppressed(var29);
                     }

                     throw var30;
                  }

                  var26.close();
                  System.out.println();
                  System.out.println("======================================");
                  System.out.println("         FILE RECEIVED");
                  System.out.println("======================================");
                  System.out.println("File Name : " + var5);
                  System.out.println("File Size : " + var20 + " bytes");
                  System.out.println("Packets   : " + var8);
                  System.out.println("File Type : " + getFileTypeName(var17));
                  System.out.println("Saved At  : " + var25.getAbsolutePath());
                  System.out.println("======================================");
                  var10 = true;
               }
            }
         }
      }

      var3.close();
      var0.close();
   }

   static void startSender() throws Exception {
      Scanner var0 = new Scanner(System.in);
      System.out.println("======================================");
      System.out.println("        UDP FILE SENDER");
      System.out.println("======================================");
      System.out.print("Enter receiver IP address: ");
      String var1 = var0.nextLine().trim();
      System.out.print("Enter file path: ");
      String var2 = var0.nextLine().trim();
      File var3 = new File(var2);
      if (!var3.exists()) {
         System.out.println("File does not exist.");
      } else if (!var3.isFile()) {
         System.out.println("The specified path is not a file.");
      } else {
         byte var4 = detectFileType(var3.getName());
         System.out.println();
         System.out.println("File information:");
         System.out.println("Name : " + var3.getName());
         System.out.println("Size : " + var3.length() + " bytes");
         System.out.println("Type : " + getFileTypeName(var4));
         long var5 = var3.length();
         int var7 = (int)Math.ceil((double)var5 / (double)1200.0F);
         System.out.println("Chunks : " + var7);
         byte[][] var8 = new byte[var7][];
         FileInputStream var9 = new FileInputStream(var3);

         try {
            for(int var10 = 0; var10 < var7; ++var10) {
               int var11 = (int)Math.min(1200L, var5 - (long)var10 * 1200L);
               byte[] var12 = new byte[var11];
               int var13 = var9.read(var12);
               if (var13 != var11) {
                  throw new IOException("Could not read complete chunk.");
               }

               var8[var10] = var12;
            }
         } catch (Throwable var21) {
            try {
               var9.close();
            } catch (Throwable var19) {
               var21.addSuppressed(var19);
            }

            throw var21;
         }

         var9.close();
         DatagramSocket var22 = new DatagramSocket();
         var22.setSoTimeout(1000);
         InetAddress var23 = InetAddress.getByName(var1);
         System.out.println();
         System.out.println("Starting UDP file transfer...");
         System.out.println();

         for(int var24 = 0; var24 < var7; ++var24) {
            boolean var25 = false;
            int var26 = 0;

            while(!var25 && var26 < 5) {
               byte[] var14 = createDataPacket(var3.getName(), var4, var24, var7, var5, var8[var24]);
               DatagramPacket var15 = new DatagramPacket(var14, var14.length, var23, 5000);
               var22.send(var15);
               System.out.println("Sent packet " + (var24 + 1) + "/" + var7 + " | " + var8[var24].length + " bytes");

               try {
                  byte[] var16 = new byte[64];
                  DatagramPacket var17 = new DatagramPacket(var16, var16.length);
                  var22.receive(var17);
                  int var18 = parseAck(var17);
                  if (var18 == var24) {
                     var25 = true;
                     System.out.println("ACK received for packet " + (var24 + 1));
                  }
               } catch (SocketTimeoutException var20) {
                  ++var26;
                  System.out.println("Timeout for packet " + (var24 + 1) + " | Retry " + var26);
               }
            }

            if (!var25) {
               System.out.println();
               System.out.println("Transfer failed at packet " + (var24 + 1));
               var22.close();
               var0.close();
               return;
            }
         }

         System.out.println();
         System.out.println("======================================");
         System.out.println("        FILE TRANSFER COMPLETE");
         System.out.println("======================================");
         System.out.println("File Name : " + var3.getName());
         System.out.println("File Size : " + var5 + " bytes");
         System.out.println("Packets   : " + var7);
         System.out.println("File Type : " + getFileTypeName(var4));
         System.out.println("======================================");
         var22.close();
         var0.close();
      }
   }

   static byte[] createDataPacket(String var0, byte var1, int var2, int var3, long var4, byte[] var6) throws IOException {
      byte[] var7 = var0.getBytes(StandardCharsets.UTF_8);
      byte var8 = 25;
      byte[] var9;
      if (var2 == 0) {
         var9 = var7;
      } else {
         var9 = new byte[0];
      }

      ByteBuffer var10 = ByteBuffer.allocate(var8 + var9.length + var6.length);
      var10.putShort((short)21828);
      var10.put((byte)1);
      var10.put((byte)1);
      var10.put(var1);
      var10.putInt(var2);
      var10.putInt(var3);
      var10.putLong(var4);
      var10.putShort((short)var9.length);
      var10.putShort((short)var6.length);
      var10.put(var9);
      var10.put(var6);
      return var10.array();
   }

   static void sendAck(DatagramSocket var0, InetAddress var1, int var2, int var3) throws IOException {
      ByteBuffer var4 = ByteBuffer.allocate(8);
      var4.putShort((short)21828);
      var4.put((byte)1);
      var4.put((byte)2);
      var4.putInt(var3);
      byte[] var5 = var4.array();
      DatagramPacket var6 = new DatagramPacket(var5, var5.length, var1, var2);
      var0.send(var6);
   }

   static int parseAck(DatagramPacket var0) {
      ByteBuffer var1 = ByteBuffer.wrap(var0.getData(), 0, var0.getLength());
      short var2 = var1.getShort();
      byte var3 = var1.get();
      byte var4 = var1.get();
      int var5 = var1.getInt();
      return var2 == 21828 && var3 == 1 && var4 == 2 ? var5 : -1;
   }

   static byte detectFileType(String var0) {
      String var1 = var0.toLowerCase();
      if (!var1.endsWith(".txt") && !var1.endsWith(".text") && !var1.endsWith(".csv") && !var1.endsWith(".java") && !var1.endsWith(".c") && !var1.endsWith(".cpp") && !var1.endsWith(".py")) {
         if (!var1.endsWith(".mp3") && !var1.endsWith(".wav") && !var1.endsWith(".aac") && !var1.endsWith(".m4a") && !var1.endsWith(".ogg")) {
            return (byte)(!var1.endsWith(".mp4") && !var1.endsWith(".avi") && !var1.endsWith(".mkv") && !var1.endsWith(".mov") && !var1.endsWith(".webm") ? 1 : 3);
         } else {
            return 2;
         }
      } else {
         return 1;
      }
   }

   static String getFileTypeName(byte var0) {
      switch (var0) {
         case 1 -> {
            return "TEXT";
         }
         case 2 -> {
            return "AUDIO";
         }
         case 3 -> {
            return "VIDEO";
         }
         default -> {
            return "UNKNOWN";
         }
      }
   }
}
