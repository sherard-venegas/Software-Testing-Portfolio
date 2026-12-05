import matplotlib as plt, requests, time, tqdm

base = "http://localhost:8080"
times = []

for i in tqdm.tqdm(range(0, 13500), desc="progress bar"):
    myObj = {       
     "manifestNo": f"4b1d2c3e-5f60-4a71-8b92-{i}",
     "carrier": { "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "name": "Campus Couriers", "contactEmail":
     "ops@campus-couriers.example" },
     "dispatchDate": "2026-11-20",
     "originWarehouse": "EDI-01",
     "parcels": [ { "tariffCode": "TRF-1", "weightKg": 2.5 }, { "tariffCode": "TRF-2", "weightKg": 0.8 } ]
    }

    start = time.time()
    requests.post(f"{base}/dispatch/manifests", json = myObj)
    times.append( time.time() - start )

times_string = ""

print(len(times))
for i in range(0, 13500):
    if(i != 13500 - 1):
        times_string += str(round(times[i], 4)) + ", "
    
    else:
        times_string += str(round(times[i], 4))

with open("data.txt", "w") as f:
    f.write(times_string)