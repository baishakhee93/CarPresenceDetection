package com.baishakhee.carvision

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.LongByReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.math.abs

interface UvcApi : Library {
    fun uvc_session_create():Pointer?
    fun uvc_session_destroy(session:Pointer)
    fun uvc_open_fd(session:Pointer,fd:Int):Int
    fun uvc_get_supported_modes(session:Pointer,modes:IntArray,max:Int):Int
    fun uvc_start_preview(session:Pointer,format:Int,width:Int,height:Int,fps:Int):Int
    fun uvc_stop_preview(session:Pointer)
    fun uvc_close_device(session:Pointer)
    fun uvc_is_previewing(session:Pointer):Int
    fun uvc_latest_frame_sequence(session:Pointer):Long
    fun uvc_frame_width(session:Pointer):Int
    fun uvc_frame_height(session:Pointer):Int
    fun uvc_copy_latest_frame_rgba_with_metadata(session:Pointer,buffer:ByteArray,length:Int,width:IntByReference,height:IntByReference,sequence:LongByReference):Int
    fun uvc_last_error(session:Pointer):String?
}
interface WindowsCameraApi:UvcApi {fun kmp_list_cameras(buffer:ByteArray,capacity:Int):Int}
class NativeCameraStream private constructor(
    private val api:UvcApi, private val session:Pointer, private val releaseDevice:()->Unit
):CameraStream {
    private var closed=false
    override val frames=flow {
        var last=Long.MIN_VALUE
        while(!closed) {
            if(api.uvc_is_previewing(session)!=1) throw CameraFailure("Native camera stream stopped")
            val w=api.uvc_frame_width(session);val h=api.uvc_frame_height(session)
            if(w in 1..4096 && h in 1..2160 && 4L*w*h<=32L*1024*1024) {
                val bytes=ByteArray(w*h*4);val width=IntByReference();val height=IntByReference();val sequence=LongByReference()
                val copied=api.uvc_copy_latest_frame_rgba_with_metadata(session,bytes,bytes.size,width,height,sequence)
                if(copied==bytes.size && width.value==w && height.value==h && sequence.value!=last) {
                    last=sequence.value;emit(Frame(w,h,bytes))
                }
            }
            delay(200)
        }
    }.flowOn(Dispatchers.IO)
    override suspend fun close()=withContext(Dispatchers.IO) {
        if(!closed){closed=true
            try{api.uvc_close_device(session)}
            finally{try{api.uvc_session_destroy(session)}finally{releaseDevice()}}
        }
    }
    companion object {
        data class Mode(val format:Int,val w:Int,val h:Int,val fps:Int)
        suspend fun open(api:UvcApi,endpoint:Int,release:()->Unit={}):NativeCameraStream=withContext(Dispatchers.IO) {
            val session=api.uvc_session_create() ?: run {release();throw CameraFailure("Cannot allocate native camera session",false)}
            try {
                check(api.uvc_open_fd(session,endpoint)==0){api.uvc_last_error(session)?:"Cannot open camera"}
                val modes=IntArray(1024*4)
                val count=api.uvc_get_supported_modes(session,modes,1024)
                check(count>0){"No video modes reported"}
                val candidates=(0 until count.coerceAtMost(1024)).map{Mode(modes[it*4],modes[it*4+1],modes[it*4+2],modes[it*4+3])}
                    .filter{it.w in 1..1920 && it.h in 1..1080 && it.fps>0}
                    .sortedBy{abs(it.w*it.h-640*480)+abs(it.fps-20)*4000}
                    .take(12)
                var good=false
                for(m in candidates) {
                    if(api.uvc_start_preview(session,m.format,m.w,m.h,m.fps)!=0) continue
                    val first=api.uvc_latest_frame_sequence(session)
                    repeat(12) {
                        if(!good){delay(150);good=api.uvc_frame_width(session)>0 && api.uvc_frame_height(session)>0 && api.uvc_latest_frame_sequence(session)!=first}
                    }
                    if(good)break
                    api.uvc_stop_preview(session)
                }
                check(good){"Camera opened but no compatible mode produced frames"}
                NativeCameraStream(api,session,release)
            } catch(t:Throwable) {
                try{api.uvc_close_device(session)}finally{try{api.uvc_session_destroy(session)}finally{release()}}
                throw t
            }
        }
    }
}
