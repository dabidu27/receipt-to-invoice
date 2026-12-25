package com.example.receipt_to_invoice.print;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class PdfFilePrintAdapter extends PrintDocumentAdapter {

    File pdfFile;
    String fileName;

    public PdfFilePrintAdapter(File pdfFile, String fileName) {
        this.pdfFile = pdfFile;
        this.fileName = fileName;
    }

    //These 2 methods are driven by the user interacting with the android printing system
    //onLayout is called when the printing dialog opens and everytime the user changes a setting that affects the layout of the printed file
    @Override
    public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes, CancellationSignal cancellationSignal, LayoutResultCallback callback, Bundle extras) {

        if(cancellationSignal.isCanceled()){
            callback.onLayoutCancelled();
            return;
        }


        PrintDocumentInfo printDocumentInfo = new PrintDocumentInfo.Builder(fileName).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build();

        //The second argument of callback.onLayoutFinished is a boolean, that tells Android to call onWrite (true), or not (false)
        callback.onLayoutFinished(printDocumentInfo, !newAttributes.equals(oldAttributes)); //we call onWrite only when the attributes in the print dialog are changed
    }

    //onWrite is called after every onLayout to write the bytes of the current format of the PDF (after the user changes settings)
    //We have to write the bytes into the ParcelFileDescriptor destionation argument
    @Override
    public void onWrite(PageRange[] pages, ParcelFileDescriptor destination, CancellationSignal cancellationSignal, WriteResultCallback callback) {

        try(InputStream is = new FileInputStream(pdfFile);
            OutputStream out = new FileOutputStream(destination.getFileDescriptor())){

            byte[] buffer = new byte[8192];
            int bytesRead;
            while((bytesRead = is.read(buffer)) != -1){
                if(cancellationSignal.isCanceled()){
                    callback.onWriteCancelled();
                    return;
                }
                out.write(buffer, 0, bytesRead);
            }
            callback.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES}); //When we finish writing the file, tell Android that we want to put all pages in the output file
        }catch (IOException e){
            callback.onWriteFailed(e.getMessage());
        }
    }
}
