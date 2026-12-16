package com.hasbreo.lottresults;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class ApkProvider extends ContentProvider {
    static final Uri URI=Uri.parse("content://com.hasbreo.lottresults.update/results.apk");
    static File file(Context c){return new File(c.getCacheDir(),"results.apk");}
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri uri){
        return URI.equals(uri)?"application/vnd.android.package-archive":null;
    }
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!URI.equals(uri)||!"r".equals(mode))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] columns,String filter,String[] args,String order){
        if(!URI.equals(uri))return null;
        String[] keys=columns==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:columns;
        MatrixCursor cursor=new MatrixCursor(keys);
        MatrixCursor.RowBuilder row=cursor.newRow();
        for(String k:keys){
            if(OpenableColumns.DISPLAY_NAME.equals(k))row.add("results.apk");
            else if(OpenableColumns.SIZE.equals(k))row.add(file(getContext()).length());
            else row.add(null);
        }
        return cursor;
    }
    public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
    public int update(Uri uri,ContentValues values,String filter,String[] args){throw new UnsupportedOperationException();}
    public int delete(Uri uri,String filter,String[] args){throw new UnsupportedOperationException();}
}
