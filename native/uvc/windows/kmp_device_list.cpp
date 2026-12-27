#include "uvc_mf_backend.h"
#include <windows.h>
#include <string>
#include <cstring>
static std::string Utf8(const std::wstring& s) {
    if(s.empty()) return {};
    int n=WideCharToMultiByte(CP_UTF8,0,s.data(),(int)s.size(),nullptr,0,nullptr,nullptr);
    if(n<=0) return {};
    std::string r(n,'\0');
    WideCharToMultiByte(CP_UTF8,0,s.data(),(int)s.size(),r.data(),n,nullptr,nullptr);
    for(auto& c:r) if(c=='\t'||c=='\r'||c=='\n') c=' ';
    return r;
}
extern "C" __declspec(dllexport) int kmp_list_cameras(char* data,int capacity) {
    try {
        std::string result;
        for(const auto& d:uvc_win::ListDevices()) {
            result+=std::to_string(d.device_id)+"\t"+std::to_string(d.vendor_id)+"\t"+std::to_string(d.product_id)+"\t"+Utf8(d.friendly_name)+"\n";
        }
        if(!data || capacity <= (int)result.size()) return -1;
        std::memcpy(data,result.data(),result.size()); data[result.size()]=0;
        return (int)result.size();
    } catch(...) { return -2; }
}
