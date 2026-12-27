# Bundled vehicle model

Google/TensorFlow published COCO SSD MobileNet quantized sample, June 29 2018.

Download source (ZIP contains detect.tflite and labelmap.txt):
https://storage.googleapis.com/download.tensorflow.org/models/tflite/coco_ssd_mobilenet_v1_1.0_quant_2018_06_29.zip

SHA-256:
- detect.tflite: e4b118e5e4531945de2e659742c7c590f7536f8d0ed26d135abcfe83b4779d13
- labelmap.txt: c7e79c855f73cbba9f33d649d60e1676eb0a974021a41696d1ac0d4b7f7e0211

Input [1,300,300,3] UINT8 RGB. Detection_PostProcess outputs boxes, zero-based class IDs, scores, count. Output indices 0,1,2,3 respectively. Label map includes placeholder at index 0, so car/bus/truck/motorcycle output class IDs are 2/5/7/3. No custom-trained model is claimed.

TensorFlow source project: https://github.com/tensorflow/tensorflow (Apache 2.0). The downloaded sample archive does not have a separate license file for model weights; consult the publisher's distribution terms for public redistribution. This copy is provided for project development and testing.
